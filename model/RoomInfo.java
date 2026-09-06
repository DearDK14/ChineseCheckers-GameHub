package model;

import java.util.ArrayList;
import java.util.List;

/** Client-side view of a room, rebuilt from ROOMS_LIST and ROOM_UPDATE broadcasts. */
public class RoomInfo {

    private final String roomId;
    private String roomName;
    private String host;
    private int playerCount;
    private int maxPlayers;
    private String status;
    private String gameType;
    private final List<String> players = new ArrayList<>();

    public RoomInfo(String roomId, String status) {
        this(roomId, roomId, "Unknown", 0, 6, status, "CHINESE_CHECKERS");
    }

    public RoomInfo(String roomId, String roomName, String host, int playerCount, int maxPlayers, String status, String gameType) {
        this.roomId = roomId;
        this.roomName = (roomName == null || roomName.isBlank()) ? roomId : roomName;
        this.host = (host == null) ? "Unknown" : host;
        this.playerCount = playerCount;
        this.maxPlayers = maxPlayers;
        this.status = (status == null) ? "WAITING" : status;
        this.gameType = (gameType == null) ? "CHINESE_CHECKERS" : gameType;
    }

    /**
     * Parses a single room entry from the wire format:
     * roomId;roomName;host;playerCount;maxPlayers;status;gameType
     */
    public static RoomInfo parse(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] tokens = raw.split(";", -1);
        if (tokens.length < 5) return null;
        String id = tokens[0];
        String name = tokens.length > 1 ? tokens[1] : id;
        String host = tokens.length > 2 ? tokens[2] : "Unknown";
        int cur = 1;
        int max = 6;
        try {
            cur = Integer.parseInt(tokens[3]);
        } catch (NumberFormatException ignored) {}
        try {
            max = Integer.parseInt(tokens[4]);
        } catch (NumberFormatException ignored) {}
        String st = tokens.length > 5 ? tokens[5] : "WAITING";
        String mode = tokens.length > 6 ? tokens[6] : "CHINESE_CHECKERS";
        return new RoomInfo(id, name, host, cur, max, st, mode);
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public void setPlayerCount(int playerCount) {
        this.playerCount = playerCount;
    }

    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    public void setPlayers(List<String> players) {
        this.players.clear();
        this.players.addAll(players);
        this.playerCount = this.players.size();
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

    public int getPlayerCount() {
        return playerCount;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public String getStatus() {
        return status;
    }

    public String getGameType() {
        return gameType;
    }

    public List<String> getPlayers() {
        return players;
    }

    @Override
    public String toString() {
        return roomName + " [" + roomId + "] • Host: " + host + " • " + playerCount + "/" + maxPlayers + " • " + status;
    }
}
