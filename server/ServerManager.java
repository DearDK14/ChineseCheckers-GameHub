package server;

import server.authentication.AuthManager;
import server.games.GameManager;
import server.games.chinesecheckers.Board;
import server.games.chinesecheckers.BotMoveHelper;
import server.games.chinesecheckers.ChineseCheckersGame;
import server.games.chinesecheckers.MoveValidator;
import server.lobby.LobbyManager;
import server.rooms.GameRoom;
import server.rooms.RoomManager;
import server.stats.StatsManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class ServerManager {

    // Grace window after an unexpected disconnect during which the
    // player's session, lobby presence, and room membership are kept
    // alive so a RESUME|sessionId from a new connection can pick up
    // right where they left off (e.g. a phone briefly losing wifi
    // mid-game shouldn't cost the player their seat).
    private static final long RECONNECT_GRACE_SECONDS = 20;
    private static final long TURN_TIMEOUT_SECONDS = 30;

    private final Map<String, ClientHandler> clients;
    private final Map<ClientHandler, String> clientSessions;
    private final Map<String, ScheduledFuture<?>> pendingDisconnectCleanup;
    private final Map<String, ScheduledFuture<?>> roomTurnTimers;

    private final AuthManager authManager;
    private final LobbyManager lobbyManager;
    private final RoomManager roomManager;
    private final GameManager gameManager;
    private final StatsManager statsManager;
    private final Map<String, List<String>> activeGameParticipants;

    private final ScheduledExecutorService scheduler;

    public ServerManager() {
        this(null, null);
    }

    public ServerManager(java.nio.file.Path accountsFile) {
        this(accountsFile, null);
    }

    public ServerManager(java.nio.file.Path accountsFile, java.nio.file.Path statsFile) {
        clients = new ConcurrentHashMap<>();
        clientSessions = new ConcurrentHashMap<>();
        pendingDisconnectCleanup = new ConcurrentHashMap<>();
        roomTurnTimers = new ConcurrentHashMap<>();
        activeGameParticipants = new ConcurrentHashMap<>();

        authManager = new AuthManager(accountsFile);
        lobbyManager = new LobbyManager();
        roomManager = new RoomManager();
        gameManager = new GameManager();
        statsManager = new StatsManager(statsFile);

        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "disconnect-cleanup");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void shutdown() {
        for (ScheduledFuture<?> future : roomTurnTimers.values()) {
            future.cancel(false);
        }
        roomTurnTimers.clear();
        for (ScheduledFuture<?> future : pendingDisconnectCleanup.values()) {
            future.cancel(false);
        }
        pendingDisconnectCleanup.clear();
        scheduler.shutdownNow();
    }

    public void addClient(ClientHandler client) {

        String clientId = generateClientId();

        clients.put(clientId, client);

        client.sendMessage(
                "CONNECTED|" + clientId
        );

        System.out.println(
                "Client registered: " + clientId
        );
    }

    public void removeClient(ClientHandler client) {

        clients.values().remove(client);

        String sessionId =
                clientSessions.remove(client);

        if (sessionId != null) {
            scheduleDisconnectCleanup(sessionId);
        }

        System.out.println(
                "Client removed."
        );
    }

    /**
     * Defers logout/lobby/room cleanup for a disconnected session by
     * RECONNECT_GRACE_SECONDS, giving the player a short window to
     * reconnect (see handleResume) before they're treated as having
     * actually left.
     */
    private void scheduleDisconnectCleanup(String sessionId) {
        if (scheduler.isShutdown()) {
            performSessionCleanup(sessionId);
            return;
        }
        try {
            ScheduledFuture<?> future = scheduler.schedule(() -> {
                pendingDisconnectCleanup.remove(sessionId);
                performSessionCleanup(sessionId);
            }, RECONNECT_GRACE_SECONDS, TimeUnit.SECONDS);

            pendingDisconnectCleanup.put(sessionId, future);
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            performSessionCleanup(sessionId);
        }
    }

    private void performSessionCleanup(String sessionId) {
        String username = lobbyManager.getUsername(sessionId);

        lobbyManager.removePlayer(sessionId);
        authManager.logout(sessionId);

        if (username != null) {
            removePlayerFromRooms(username);
            broadcastLobbyUpdate();
        }
    }

    private void handleResume(ClientHandler client, String[] parts) {

        if (parts.length < 2) {
            client.sendMessage("RESUME_FAILED|Session ID required");
            return;
        }

        String sessionId = parts[1];

        ScheduledFuture<?> pending = pendingDisconnectCleanup.remove(sessionId);

        if (pending == null || !authManager.isLoggedIn(sessionId)) {

            if (pending != null) {
                pending.cancel(false);
            }

            client.sendMessage("RESUME_FAILED|No resumable session");
            return;
        }

        pending.cancel(false);

        String username = authManager.getUsername(sessionId);

        clientSessions.put(client, sessionId);

        client.sendMessage("RESUME_SUCCESS|" + sessionId + "|" + username);

        System.out.println(username + " resumed their session.");

        // Re-sync whatever the player was looking at.
        for (GameRoom room : roomManager.getRoomsContaining(username)) {

            client.sendMessage(
                    "ROOM_UPDATE|" + room.getRoomId()
                            + "|" + room.getStatus()
                            + "|" + String.join(",", room.getPlayers()) + ","
            );

            ChineseCheckersGame game = gameManager.getGame(room.getRoomId());

            if (game != null) {
                client.sendMessage("GAME_STARTED|" + room.getRoomId());
                sendGameState(client, room.getRoomId(), game);
            }
        }
    }

    public void handleMessage(
            ClientHandler client,
            String message) {

        String[] parts =
                message.split("\\|");

        if (parts.length == 0) {
            return;
        }

        String command =
                parts[0].toUpperCase();

        switch (command) {

            case "PING":
                client.sendMessage("PONG");
                break;

            case "REGISTER":
                handleRegister(client, parts);
                break;

            case "LOGIN":
                handleLogin(client, parts);
                break;

            case "LOGOUT":
                handleLogout(client);
                break;

            case "RESUME":
                handleResume(client, parts);
                break;

            case "LOBBY":
                handleLobby(client);
                break;

            case "LIST_ROOMS":
                handleListRooms(client);
                break;

            case "CREATE_ROOM":
                handleCreateRoom(client, parts);
                break;

            case "JOIN_ROOM":
                handleJoinRoom(client, parts);
                break;

            case "LEAVE_ROOM":
                handleLeaveRoom(client, parts);
                break;

            case "START_ROOM":
                handleStartRoom(client, parts);
                break;

            case "MOVE":
                handleMove(client, parts);
                break;

            case "END_TURN":
                handleEndTurn(client, parts);
                break;

            case "GAME_STATE":
                handleGameState(client, parts);
                break;

            case "BROADCAST":
                handleBroadcast(client, parts);
                break;

            case "CHAT":
                handleChat(client, parts);
                break;

            case "GET_STATS":
                handleGetStats(client);
                break;

            case "LEADERBOARD":
                handleLeaderboard(client);
                break;

            default:
                client.sendMessage(
                        "ERROR|Unknown command"
                );
        }
    }

    private void handleRegister(
            ClientHandler client,
            String[] parts) {

        if (parts.length < 3) {
            client.sendMessage(
                    "REGISTER_FAILED|Invalid data"
            );
            return;
        }

        String username = parts[1];
        String password = parts[2];

        boolean registered =
                authManager.register(
                        username,
                        password
                );

        if (registered) {
            client.sendMessage(
                    "REGISTER_SUCCESS"
            );
        } else {
            client.sendMessage(
                    "REGISTER_FAILED|Username already exists or invalid data"
            );
        }
    }

    private void handleLogin(
            ClientHandler client,
            String[] parts) {

        if (parts.length < 3) {
            client.sendMessage(
                    "LOGIN_FAILED|Invalid data"
            );
            return;
        }

        String username = parts[1];
        String password = parts[2];

        String sessionId =
                authManager.login(
                        username,
                        password
                );

        if (sessionId == null) {
            client.sendMessage(
                    "LOGIN_FAILED|Invalid username or password"
            );
            return;
        }

        if (lobbyManager.isPlayerOnline(username)) {

            authManager.logout(sessionId);

            client.sendMessage(
                    "LOGIN_FAILED|Player already online"
            );

            return;
        }

        clientSessions.put(
                client,
                sessionId
        );

        lobbyManager.addPlayer(
                sessionId,
                username
        );

        client.sendMessage(
                "LOGIN_SUCCESS|"
                        + sessionId
                        + "|"
                        + username
        );

        System.out.println(
                username + " logged in."
        );

        broadcastLobbyUpdate();
        client.sendMessage(buildRoomsListPayload());
        sendPlayerStats(client, username);
    }

    private void handleLogout(
            ClientHandler client) {

        String sessionId =
                clientSessions.get(client);

        if (sessionId == null) {
            client.sendMessage(
                    "LOGOUT_FAILED|Not logged in"
            );
            return;
        }

        String username =
                lobbyManager.getUsername(sessionId);

        lobbyManager.removePlayer(sessionId);
        authManager.logout(sessionId);
        clientSessions.remove(client);

        if (username != null) {
            removePlayerFromRooms(username);
        }

        client.sendMessage(
                "LOGOUT_SUCCESS"
        );

        broadcastLobbyUpdate();
        broadcastRoomsList();
    }

    private void handleLobby(
            ClientHandler client) {

        if (!isLoggedIn(client)) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        StringBuilder response =
                new StringBuilder("LOBBY|");

        for (String username :
                lobbyManager.getOnlinePlayers()) {

            response.append(username)
                    .append(",");
        }

        client.sendMessage(
                response.toString()
        );
    }

    private void handleCreateRoom(
            ClientHandler client,
            String[] parts) {

        String username =
                getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 3) {
            client.sendMessage(
                    "CREATE_ROOM_FAILED|Invalid data"
            );
            return;
        }

        String gameType = parts[1];

        int maxPlayers;

        try {
            maxPlayers =
                    Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {

            client.sendMessage(
                    "CREATE_ROOM_FAILED|Invalid player count"
            );
            return;
        }

        String roomName = (parts.length > 3 && !parts[3].isBlank()) ? parts[3].trim() : null;

        GameRoom room =
                roomManager.createRoom(
                        username,
                        gameType,
                        maxPlayers,
                        roomName
                );

        if (room == null) {
            client.sendMessage(
                    "CREATE_ROOM_FAILED|Could not create room"
            );
            return;
        }

        client.sendMessage(
                "CREATE_ROOM_SUCCESS|"
                        + room.getRoomId()
                        + "|"
                        + room.getRoomName()
        );

        System.out.println(
                username
                        + " created room "
                        + room.getRoomId()
        );

        broadcastRoomsList();
        broadcastRoomUpdate(room.getRoomId());
    }

    private void handleJoinRoom(
            ClientHandler client,
            String[] parts) {

        String username =
                getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 2) {
            client.sendMessage(
                    "JOIN_ROOM_FAILED|Room ID required"
            );
            return;
        }

        String roomId = parts[1];

        boolean joined =
                roomManager.joinRoom(
                        roomId,
                        username
                );

        if (!joined) {
            client.sendMessage(
                    "JOIN_ROOM_FAILED|Unable to join room"
            );
            return;
        }

        GameRoom room = roomManager.getRoom(roomId);
        String rName = (room != null) ? room.getRoomName() : roomId;
        client.sendMessage(
                "JOIN_ROOM_SUCCESS|"
                        + roomId
                        + "|"
                        + rName
        );

        broadcastRoomUpdate(roomId);
        broadcastRoomsList();
    }

    private void handleLeaveRoom(
            ClientHandler client,
            String[] parts) {

        String username =
                getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 2) {
            client.sendMessage(
                    "LEAVE_ROOM_FAILED|Room ID required"
            );
            return;
        }

        String roomId = parts[1];

        GameRoom room = roomManager.getRoom(roomId);
        boolean wasPlaying = (room != null && room.getStatus() == GameRoom.RoomStatus.PLAYING);

        boolean left =
                roomManager.leaveRoom(
                        roomId,
                        username
                );

        if (!left) {
            client.sendMessage(
                    "LEAVE_ROOM_FAILED|Unable to leave room"
            );
            return;
        }

        client.sendMessage(
                "LEAVE_ROOM_SUCCESS|"
                        + roomId
        );

        if (roomManager.getRoom(roomId) == null) {
            cancelTurnTimeout(roomId);
            activeGameParticipants.remove(roomId);
            gameManager.removeGame(roomId);
        } else if (wasPlaying) {
            cancelTurnTimeout(roomId);
            gameManager.removeGame(roomId);
            List<String> participants = activeGameParticipants.remove(roomId);
            GameRoom currentRoom = roomManager.getRoom(roomId);
            if (currentRoom != null) {
                currentRoom.finishGame();
                List<String> remaining = currentRoom.getPlayers();
                String winner = (remaining != null && !remaining.isEmpty()) ? remaining.get(0) : "No winner";
                recordCompletedMatch(participants, remaining, winner);
                broadcast(
                        "GAME_FINISHED|"
                                + roomId
                                + "|"
                                + winner
                                + "|EXIT|"
                                + username
                );
            }
        }

        broadcastRoomUpdate(roomId);
        broadcastRoomsList();
    }

    private void handleStartRoom(
            ClientHandler client,
            String[] parts) {

        String username =
                getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 2) {
            client.sendMessage(
                    "START_ROOM_FAILED|Room ID required"
            );
            return;
        }

        String roomId = parts[1];

        GameRoom room =
                roomManager.getRoom(roomId);

        if (room == null) {
            client.sendMessage(
                    "START_ROOM_FAILED|Room not found"
            );
            return;
        }

        if (!room.getHost().equals(username)) {
            client.sendMessage(
                    "START_ROOM_FAILED|Only host can start the room"
            );
            return;
        }

        if (!roomManager.startRoom(roomId)) {
            client.sendMessage(
                    "START_ROOM_FAILED|Room cannot be started"
            );
            return;
        }

        if (!"CHINESE_CHECKERS".equalsIgnoreCase(
                room.getGameType())) {

            client.sendMessage(
                    "START_ROOM_FAILED|Unsupported game"
            );

            return;
        }

        ChineseCheckersGame game =
                gameManager.createGame(room);

        if (game == null) {

            client.sendMessage(
                    "START_ROOM_FAILED|Game could not be created"
            );

            return;
        }

        game.startGame();
        activeGameParticipants.put(roomId, new ArrayList<>(game.getPlayers()));

        scheduleTurnTimeout(roomId);

        broadcastGameStarted(roomId);

        broadcastRoomUpdate(roomId);
        broadcastRoomsList();
    }

    private void handleMove(
            ClientHandler client,
            String[] parts) {

        String username =
                getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 6) {

            client.sendMessage(
                    "MOVE_FAILED|Invalid move data"
            );

            return;
        }

        String roomId = parts[1];

        int fromRow;
        int fromCol;
        int toRow;
        int toCol;

        try {

            fromRow = Integer.parseInt(parts[2]);
            fromCol = Integer.parseInt(parts[3]);
            toRow = Integer.parseInt(parts[4]);
            toCol = Integer.parseInt(parts[5]);

        } catch (NumberFormatException e) {

            client.sendMessage(
                    "MOVE_FAILED|Invalid coordinates"
            );

            return;
        }

        ChineseCheckersGame game =
                gameManager.getGame(roomId);

        if (game == null) {

            client.sendMessage(
                    "MOVE_FAILED|Game not found"
            );

            return;
        }

        boolean moved =
                game.makeMove(
                        username,
                        fromRow,
                        fromCol,
                        toRow,
                        toCol
                );

        if (!moved) {

            client.sendMessage(
                    "MOVE_FAILED|Invalid move"
            );

            return;
        }

        broadcastGameState(roomId);

        if (game.isFinished()) {
            cancelTurnTimeout(roomId);
            List<String> participants = activeGameParticipants.remove(roomId);
            recordCompletedMatch(participants, game.getPlayers(), game.getWinner());

            broadcast(
                    "GAME_FINISHED|"
                            + roomId
                            + "|"
                            + game.getWinner()
                            + "|NORMAL"
            );

            return;
        }



        scheduleTurnTimeout(roomId);
        broadcast(
                "TURN_CHANGED|"
                        + roomId
                        + "|"
                        + game.getCurrentPlayer()
        );
    }

    private void handleEndTurn(
            ClientHandler client,
            String[] parts) {

        String username = getLoggedInUsername(client);

        if (username == null) {
            client.sendMessage("ERROR|Login required");
            return;
        }

        if (parts.length < 2) {
            client.sendMessage("END_TURN_FAILED|Room ID required");
            return;
        }

        String roomId = parts[1];

        ChineseCheckersGame game = gameManager.getGame(roomId);

        if (game == null) {
            client.sendMessage("END_TURN_FAILED|Game not found");
            return;
        }

        if (!game.endTurn(username)) {
            client.sendMessage("END_TURN_FAILED|No open jump chain");
            return;
        }

        scheduleTurnTimeout(roomId);
        broadcastGameState(roomId);

        broadcast(
                "TURN_CHANGED|"
                        + roomId
                        + "|"
                        + game.getCurrentPlayer()
        );
    }

    private void handleGameState(
            ClientHandler client,
            String[] parts) {

        if (!isLoggedIn(client)) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 2) {
            client.sendMessage(
                    "GAME_STATE_FAILED|Room ID required"
            );
            return;
        }

        String roomId = parts[1];

        ChineseCheckersGame game =
                gameManager.getGame(roomId);

        if (game == null) {
            client.sendMessage(
                    "GAME_STATE_FAILED|Game not found"
            );
            return;
        }

        sendGameState(
                client,
                roomId,
                game
        );
    }

    private void broadcastGameStarted(
            String roomId) {

        GameRoom room =
                roomManager.getRoom(roomId);

        if (room == null) {
            return;
        }

        for (ClientHandler client :
                clients.values()) {

            String username =
                    getLoggedInUsername(client);

            if (username != null &&
                room.containsPlayer(username)) {

                client.sendMessage(
                        "GAME_STARTED|"
                                + roomId
                );
            }
        }
    }

    private void broadcastGameState(
            String roomId) {

        GameRoom room =
                roomManager.getRoom(roomId);

        ChineseCheckersGame game =
                gameManager.getGame(roomId);

        if (room == null || game == null) {
            return;
        }

        for (ClientHandler client :
                clients.values()) {

            String username =
                    getLoggedInUsername(client);

            if (username != null &&
                room.containsPlayer(username)) {

                sendGameState(
                        client,
                        roomId,
                        game
                );
            }
        }
    }

    private void sendGameState(
            ClientHandler client,
            String roomId,
            ChineseCheckersGame game) {

        client.sendMessage(
                "GAME_STATE|"
                        + roomId
                        + "|"
                        + game.getStatus()
                        + "|"
                        + game.getCurrentPlayer()
                        + "|"
                        + game.getBoard()
                                .getBoardState()
        );
    }

    private void broadcastRoomUpdate(
            String roomId) {

        GameRoom room =
                roomManager.getRoom(roomId);

        if (room == null) {
            return;
        }

        StringBuilder message =
                new StringBuilder(
                        "ROOM_UPDATE|"
                                + roomId
                                + "|"
                                + room.getStatus()
                                + "|"
                );

        for (String player :
                room.getPlayers()) {

            message.append(player)
                    .append(",");
        }

        for (ClientHandler client :
                clients.values()) {

            String username =
                    getLoggedInUsername(client);

            if (username != null &&
                room.containsPlayer(username)) {

                client.sendMessage(
                        message.toString()
                );
            }
        }
    }

    private void removePlayerFromRooms(
            String username) {

        for (GameRoom room :
                roomManager.getRoomsContaining(username)) {

            String roomId = room.getRoomId();
            boolean wasPlaying = (room.getStatus() == GameRoom.RoomStatus.PLAYING);

            roomManager.leaveRoom(roomId, username);

            if (roomManager.getRoom(roomId) == null) {
                cancelTurnTimeout(roomId);
                activeGameParticipants.remove(roomId);
                gameManager.removeGame(roomId);
            } else if (wasPlaying) {
                cancelTurnTimeout(roomId);
                gameManager.removeGame(roomId);
                List<String> participants = activeGameParticipants.remove(roomId);
                room.finishGame();
                List<String> remaining = room.getPlayers();
                String winner = (remaining != null && !remaining.isEmpty()) ? remaining.get(0) : "No winner";
                recordCompletedMatch(participants, remaining, winner);
                broadcast(
                        "GAME_FINISHED|"
                                + roomId
                                + "|"
                                + winner
                                + "|EXIT|"
                                + username
                );
            }

            broadcastRoomUpdate(roomId);
        }
        broadcastRoomsList();
    }

    private void handleBroadcast(
            ClientHandler client,
            String[] parts) {

        if (!isLoggedIn(client)) {
            client.sendMessage(
                    "ERROR|Login required"
            );
            return;
        }

        if (parts.length < 2) {
            client.sendMessage(
                    "ERROR|Message required"
            );
            return;
        }

        // If client sends BROADCAST|roomId|message, forward to handleChat
        if (parts.length >= 3) {
            handleChat(client, parts);
            return;
        }

        broadcast(
                "SERVER|" + getMessage(parts)
        );
    }

    private void handleChat(
            ClientHandler client,
            String[] parts) {

        if (!isLoggedIn(client)) {
            client.sendMessage("ERROR|Login required");
            return;
        }

        if (parts.length < 3) {
            client.sendMessage("ERROR|Room and message required");
            return;
        }

        String roomId = parts[1];
        StringBuilder msgBuilder = new StringBuilder();
        for (int i = 2; i < parts.length; i++) {
            if (i > 2) msgBuilder.append("|");
            msgBuilder.append(parts[i]);
        }
        String message = msgBuilder.toString();
        String sender = getLoggedInUsername(client);
        if (sender == null) {
            sender = "Player";
        }

        broadcast("CHAT|" + roomId + "|" + sender + "|" + message);
    }

    private void handleGetStats(ClientHandler client) {
        String username = getLoggedInUsername(client);
        if (username == null) {
            client.sendMessage("ERROR|Login required");
            return;
        }
        sendPlayerStats(client, username);
    }

    private void handleLeaderboard(ClientHandler client) {
        String payload = statsManager.formatLeaderboardPayload(10);
        client.sendMessage("LEADERBOARD|" + payload);
    }

    private void sendPlayerStats(ClientHandler client, String username) {
        if (client == null || username == null) {
            return;
        }
        StatsManager.PlayerStats stats = statsManager.getStats(username);
        client.sendMessage("PLAYER_STATS|" + username + "|" + stats.wins + "|" + stats.gamesPlayed);
    }

    private void recordCompletedMatch(List<String> trackedParticipants, List<String> fallbackPlayers, String winner) {
        List<String> participants = (trackedParticipants != null && !trackedParticipants.isEmpty())
                ? trackedParticipants
                : fallbackPlayers;
        statsManager.recordMatch(participants, winner);

        if (participants != null) {
            for (String player : participants) {
                if (StatsManager.isEligibleUser(player)) {
                    for (ClientHandler c : clients.values()) {
                        if (player.equals(getLoggedInUsername(c))) {
                            sendPlayerStats(c, player);
                        }
                    }
                }
            }
        }
    }

    private void broadcastLobbyUpdate() {

        StringBuilder message =
                new StringBuilder("LOBBY_UPDATE|");

        for (String username :
                lobbyManager.getOnlinePlayers()) {

            message.append(username)
                    .append(",");
        }

        broadcast(message.toString());
    }

    public String buildRoomsListPayload() {
        StringBuilder sb = new StringBuilder("ROOMS_LIST|");
        boolean first = true;
        for (GameRoom room : roomManager.getAllRooms()) {
            if (room.getStatus() == GameRoom.RoomStatus.CLOSED) {
                continue;
            }
            if (!first) {
                sb.append("#");
            }
            // roomId;roomName;host;playerCount;maxPlayers;status;gameType
            sb.append(room.getRoomId()).append(";")
              .append(room.getRoomName()).append(";")
              .append(room.getHost()).append(";")
              .append(room.getPlayerCount()).append(";")
              .append(room.getMaxPlayers()).append(";")
              .append(room.getStatus().name()).append(";")
              .append(room.getGameType());
            first = false;
        }
        return sb.toString();
    }

    public void broadcastRoomsList() {
        broadcast(buildRoomsListPayload());
    }

    private void handleListRooms(ClientHandler client) {
        if (!isLoggedIn(client)) {
            client.sendMessage("ERROR|Login required");
            return;
        }
        client.sendMessage(buildRoomsListPayload());
    }

    public void broadcast(String message) {

        for (ClientHandler client :
                clients.values()) {

            client.sendMessage(message);
        }
    }

    private boolean isLoggedIn(
            ClientHandler client) {

        String sessionId = clientSessions.get(client);
        if (sessionId == null) {
            return false;
        }

        if (!authManager.isLoggedIn(sessionId)) {
            clientSessions.remove(client);
            lobbyManager.removePlayer(sessionId);
            return false;
        }

        return true;
    }

    private String getLoggedInUsername(
            ClientHandler client) {

        String sessionId =
                clientSessions.get(client);

        if (sessionId == null) {
            return null;
        }

        String username = authManager.getUsername(sessionId);
        if (username == null) {
            clientSessions.remove(client);
            lobbyManager.removePlayer(sessionId);
            return null;
        }

        return username;
    }

    private String getMessage(
            String[] parts) {

        if (parts.length < 2) {
            return "";
        }

        StringBuilder message =
                new StringBuilder(parts[1]);

        for (int i = 2; i < parts.length; i++) {

            message.append("|")
                    .append(parts[i]);
        }

        return message.toString();
    }

    private String generateClientId() {

        return UUID.randomUUID()
                .toString()
                .substring(0, 8);
    }

    public int getClientCount() {
        return clients.size();
    }

    public int getOnlinePlayerCount() {
        return lobbyManager.getOnlinePlayerCount();
    }

    public int getRoomCount() {
        return roomManager.getRoomCount();
    }

    public int getGameCount() {
        return gameManager.getGameCount();
    }

    public AuthManager getAuthManager() {
        return authManager;
    }

    public LobbyManager getLobbyManager() {
        return lobbyManager;
    }

    public RoomManager getRoomManager() {
        return roomManager;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    private void scheduleTurnTimeout(String roomId) {
        cancelTurnTimeout(roomId);
        if (scheduler.isShutdown()) {
            return;
        }

        try {
            ScheduledFuture<?> future = scheduler.schedule(() -> {
                try {
                    handleTurnTimeout(roomId);
                } catch (Exception e) {
                    System.err.println("Error handling turn timeout for room " + roomId + ": " + e.getMessage());
                }
            }, TURN_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            roomTurnTimers.put(roomId, future);
        } catch (java.util.concurrent.RejectedExecutionException ignored) {}
    }

    private void cancelTurnTimeout(String roomId) {
        ScheduledFuture<?> future = roomTurnTimers.remove(roomId);
        if (future != null) {
            future.cancel(false);
        }
    }

    private int[] findValidMoveForPlayer(ChineseCheckersGame game, String player) {
        return BotMoveHelper.findBestAutoMove(game, player);
    }

    private synchronized void handleTurnTimeout(String roomId) {
        ChineseCheckersGame game = gameManager.getGame(roomId);
        if (game == null || game.getStatus() != ChineseCheckersGame.GameStatus.PLAYING) {
            cancelTurnTimeout(roomId);
            return;
        }

        String timedOutPlayer = game.getCurrentPlayer();

        // If player didn't move any marble within 30s, automatically execute a valid legal move!
        int[] autoMove = findValidMoveForPlayer(game, timedOutPlayer);
        if (autoMove != null) {
            boolean moved = game.makeMove(timedOutPlayer, autoMove[0], autoMove[1], autoMove[2], autoMove[3]);
            if (moved) {
                System.out.println("Auto-moved for timed-out player " + timedOutPlayer + " in room " + roomId + ": (" + autoMove[0] + "," + autoMove[1] + ") -> (" + autoMove[2] + "," + autoMove[3] + ")");
                broadcast("MOVE|" + roomId + "|" + timedOutPlayer + "|" + autoMove[0] + "|" + autoMove[1] + "|" + autoMove[2] + "|" + autoMove[3]);
                broadcastGameState(roomId);

                if (game.isFinished()) {
                    cancelTurnTimeout(roomId);
                    List<String> participants = activeGameParticipants.remove(roomId);
                    recordCompletedMatch(participants, game.getPlayers(), game.getWinner());
                    broadcast("GAME_FINISHED|" + roomId + "|" + game.getWinner() + "|NORMAL");
                    return;
                }

                scheduleTurnTimeout(roomId);
                broadcast("TURN_CHANGED|" + roomId + "|" + game.getCurrentPlayer());
                return;
            }
        }

        // Fallback: If no valid move was possible, skip turn
        String nextPlayer = game.skipTurn();
        System.out.println("Turn timed out in room " + roomId + " for player " + timedOutPlayer + ". Next: " + nextPlayer);

        broadcast("TURN_TIMEOUT|" + roomId + "|" + timedOutPlayer + "|" + nextPlayer);
        broadcast("TURN_CHANGED|" + roomId + "|" + nextPlayer);
        broadcastGameState(roomId);

        // Schedule next player's 30 seconds
        scheduleTurnTimeout(roomId);
    }
}