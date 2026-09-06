package server.games;

import server.games.chinesecheckers.ChineseCheckersGame;
import server.rooms.GameRoom;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GameManager {

    private final Map<String, ChineseCheckersGame> games;

    public GameManager() {
        games = new ConcurrentHashMap<>();
    }

    public synchronized ChineseCheckersGame createGame(
            GameRoom room) {

        if (room == null) {
            return null;
        }

        String roomId = room.getRoomId();

        if (games.containsKey(roomId)) {
            return games.get(roomId);
        }

        ChineseCheckersGame game =
                new ChineseCheckersGame(
                        room.getPlayers()
                );

        games.put(roomId, game);

        return game;
    }

    public ChineseCheckersGame getGame(
            String roomId) {

        if (roomId == null) {
            return null;
        }

        return games.get(roomId);
    }

    public boolean hasGame(
            String roomId) {

        return games.containsKey(roomId);
    }

    public boolean removeGame(
            String roomId) {

        return games.remove(roomId) != null;
    }

    public int getGameCount() {

        return games.size();
    }

    public void clearGames() {

        games.clear();
    }
}