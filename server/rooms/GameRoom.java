package server.rooms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameRoom {

    public enum RoomStatus {
        WAITING,
        STARTING,
        PLAYING,
        FINISHED,
        CLOSED
    }

    private final String roomId;
    private final String roomName;
    private final String host;
    private final String gameType;
    private final int maxPlayers;

    private final List<String> players;

    private RoomStatus status;

    public GameRoom(
            String roomId,
            String host,
            String gameType,
            int maxPlayers) {

        this(roomId, host, gameType, maxPlayers, roomId);
    }

    public GameRoom(
            String roomId,
            String host,
            String gameType,
            int maxPlayers,
            String roomName) {

        this.roomId = roomId;
        this.roomName = (roomName == null || roomName.isBlank()) ? roomId : roomName.trim();
        this.host = host;
        this.gameType = gameType;
        this.maxPlayers = maxPlayers;

        players = Collections.synchronizedList(
                new ArrayList<>()
        );

        status = RoomStatus.WAITING;

        players.add(host);
    }

    public synchronized boolean addPlayer(
            String username) {

        if (username == null ||
            username.isBlank()) {
            return false;
        }

        if (players.contains(username)) {
            return false;
        }

        if (players.size() >= maxPlayers) {
            return false;
        }

        if (status != RoomStatus.WAITING) {
            return false;
        }

        players.add(username);

        return true;
    }

    public synchronized boolean removePlayer(
            String username) {

        if (username == null) {
            return false;
        }

        return players.remove(username);
    }

    public synchronized boolean containsPlayer(
            String username) {

        return players.contains(username);
    }

    public synchronized boolean isFull() {

        return players.size() >= maxPlayers;
    }

    public synchronized int getPlayerCount() {

        return players.size();
    }

    public synchronized List<String> getPlayers() {

        return new ArrayList<>(players);
    }

    public synchronized boolean startGame() {

        if (players.size() < 2 ||
            status != RoomStatus.WAITING) {
            return false;
        }

        status = RoomStatus.PLAYING;

        return true;
    }

    public synchronized void setStarting() {

        if (status == RoomStatus.WAITING) {
            status = RoomStatus.STARTING;
        }
    }

    public synchronized void finishGame() {

        status = RoomStatus.FINISHED;
    }

    public synchronized void closeRoom() {

        status = RoomStatus.CLOSED;
        players.clear();
    }

    public String getRoomId() {

        return roomId;
    }

    public String getRoomName() {

        return roomName;
    }

    public String getHost() {

        return host;
    }

    public String getGameType() {

        return gameType;
    }

    public int getMaxPlayers() {

        return maxPlayers;
    }

    public synchronized RoomStatus getStatus() {

        return status;
    }
}