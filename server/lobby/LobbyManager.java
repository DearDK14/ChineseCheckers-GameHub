package server.lobby;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LobbyManager {

    private final Map<String, String> onlinePlayers;

    public LobbyManager() {
        onlinePlayers = new ConcurrentHashMap<>();
    }

    public boolean addPlayer(
            String sessionId,
            String username) {

        if (sessionId == null ||
            sessionId.isBlank() ||
            username == null ||
            username.isBlank()) {
            return false;
        }

        onlinePlayers.put(sessionId, username);

        return true;
    }

    public boolean removePlayer(
            String sessionId) {

        return onlinePlayers.remove(sessionId) != null;
    }

    public String getUsername(
            String sessionId) {

        return onlinePlayers.get(sessionId);
    }

    public boolean isOnline(
            String sessionId) {

        return onlinePlayers.containsKey(sessionId);
    }

    public boolean isPlayerOnline(
            String username) {

        return onlinePlayers.containsValue(username);
    }

    public Set<String> getOnlinePlayers() {

        return Set.copyOf(
                onlinePlayers.values()
        );
    }

    public int getOnlinePlayerCount() {

        return onlinePlayers.size();
    }

    public void clear() {

        onlinePlayers.clear();
    }
}