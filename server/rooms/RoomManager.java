package server.rooms;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RoomManager {

    private final Map<String, GameRoom> rooms;

    public RoomManager() {
        rooms = new ConcurrentHashMap<>();
    }

    public GameRoom createRoom(
            String host,
            String gameType,
            int maxPlayers) {

        return createRoom(host, gameType, maxPlayers, null, GameRoom.DEFAULT_TURN_SECONDS);
    }

    public GameRoom createRoom(
            String host,
            String gameType,
            int maxPlayers,
            String roomName) {

        return createRoom(host, gameType, maxPlayers, roomName, GameRoom.DEFAULT_TURN_SECONDS);
    }

    public GameRoom createRoom(
            String host,
            String gameType,
            int maxPlayers,
            String roomName,
            int turnSeconds) {

        if (host == null ||
            host.isBlank() ||
            gameType == null ||
            gameType.isBlank()) {
            return null;
        }

        if (maxPlayers < 2 || maxPlayers > 6) {
            return null;
        }

        String roomId = generateRoomId();

        GameRoom room = new GameRoom(
                roomId,
                host,
                gameType,
                maxPlayers,
                roomName,
                turnSeconds
        );

        rooms.put(roomId, room);

        return room;
    }

    public boolean removeRoom(String roomId) {

        GameRoom room = rooms.remove(roomId);

        if (room != null) {
            room.closeRoom();
            return true;
        }

        return false;
    }

    public GameRoom getRoom(String roomId) {

        if (roomId == null) {
            return null;
        }

        return rooms.get(roomId);
    }

    public boolean joinRoom(
            String roomId,
            String username) {

        GameRoom room = getRoom(roomId);

        if (room == null) {
            return false;
        }

        return room.addPlayer(username);
    }

    public boolean leaveRoom(
            String roomId,
            String username) {

        GameRoom room = getRoom(roomId);

        if (room == null) {
            return false;
        }

        boolean removed =
                room.removePlayer(username);

        if (!removed) {
            return false;
        }

        if (room.getPlayerCount() == 0) {
            removeRoom(roomId);
        }

        return true;
    }

    public boolean startRoom(String roomId) {

        GameRoom room = getRoom(roomId);

        if (room == null) {
            return false;
        }

        return room.startGame();
    }

    public GameRoom findAvailableRoom(String gameType, String excludeUsername) {
        for (GameRoom room : rooms.values()) {
            if (room.getStatus() == GameRoom.RoomStatus.WAITING
                    && !room.isFull()
                    && (gameType == null || gameType.equalsIgnoreCase(room.getGameType()))
                    && (excludeUsername == null || !room.containsPlayer(excludeUsername))) {
                return room;
            }
        }
        return null;
    }

    public boolean roomExists(String roomId) {

        return rooms.containsKey(roomId);
    }

    public java.util.List<GameRoom> getRoomsContaining(
            String username) {

        java.util.List<GameRoom> result =
                new java.util.ArrayList<>();

        for (GameRoom room : rooms.values()) {

            if (room.containsPlayer(username)) {
                result.add(room);
            }
        }

        return result;
    }

    public java.util.Collection<GameRoom> getAllRooms() {
        return rooms.values();
    }

    public int getRoomCount() {

        return rooms.size();
    }

    private String generateRoomId() {

        return UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }
}
