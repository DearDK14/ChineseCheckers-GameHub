package server.stats;

import server.authentication.AuthManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks persistent player match statistics (wins and games played)
 * and builds ranked leaderboard snapshots for verified player accounts.
 */
public class StatsManager {

    public static class PlayerStats {
        public final int wins;
        public final int gamesPlayed;

        public PlayerStats(int wins, int gamesPlayed) {
            this.wins = Math.max(0, wins);
            this.gamesPlayed = Math.max(this.wins, gamesPlayed);
        }

        public int getWinRatePercent() {
            if (gamesPlayed <= 0) {
                return 0;
            }
            return (int) Math.round((wins * 100.0) / gamesPlayed);
        }
    }

    public static class LeaderboardEntry {
        public final String username;
        public final int wins;
        public final int gamesPlayed;

        public LeaderboardEntry(String username, int wins, int gamesPlayed) {
            this.username = username;
            this.wins = Math.max(0, wins);
            this.gamesPlayed = Math.max(this.wins, gamesPlayed);
        }

        public int getWinRatePercent() {
            if (gamesPlayed <= 0) {
                return 0;
            }
            return (int) Math.round((wins * 100.0) / gamesPlayed);
        }
    }

    private final Path storageFile;
    private final Map<String, PlayerStats> statsMap;

    public StatsManager() {
        this(null);
    }

    public StatsManager(Path storageFile) {
        this.storageFile = storageFile;
        this.statsMap = new ConcurrentHashMap<>();
        if (storageFile != null) {
            loadFromFile();
        }
    }

    public static boolean isEligibleUser(String username) {
        return username != null
                && !username.startsWith("Guest_")
                && AuthManager.isValidUsername(username);
    }

    public synchronized void recordMatch(List<String> participants, String winner) {
        Set<String> uniquePlayers = new HashSet<>();
        if (participants != null) {
            for (String p : participants) {
                if (isEligibleUser(p)) {
                    uniquePlayers.add(p);
                }
            }
        }
        boolean hasEligibleWinner = isEligibleUser(winner);
        if (hasEligibleWinner) {
            uniquePlayers.add(winner);
        }
        if (uniquePlayers.isEmpty()) {
            return;
        }

        for (String player : uniquePlayers) {
            PlayerStats current = statsMap.getOrDefault(player, new PlayerStats(0, 0));
            int nextWins = current.wins + (hasEligibleWinner && player.equals(winner) ? 1 : 0);
            int nextGames = current.gamesPlayed + 1;
            statsMap.put(player, new PlayerStats(nextWins, nextGames));
        }

        saveToFile();
    }

    public PlayerStats getStats(String username) {
        if (!isEligibleUser(username)) {
            return new PlayerStats(0, 0);
        }
        return statsMap.getOrDefault(username, new PlayerStats(0, 0));
    }

    public List<LeaderboardEntry> getTopLeaderboard(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (Map.Entry<String, PlayerStats> e : statsMap.entrySet()) {
            entries.add(new LeaderboardEntry(e.getKey(), e.getValue().wins, e.getValue().gamesPlayed));
        }
        entries.sort(Comparator
                .comparingInt((LeaderboardEntry e) -> e.wins).reversed()
                .thenComparing(Comparator.comparingInt(LeaderboardEntry::getWinRatePercent).reversed())
                .thenComparing(Comparator.comparingInt((LeaderboardEntry e) -> e.gamesPlayed).reversed())
                .thenComparing(e -> e.username));

        if (limit > 0 && entries.size() > limit) {
            return entries.subList(0, limit);
        }
        return entries;
    }

    public String formatLeaderboardPayload(int limit) {
        List<LeaderboardEntry> entries = getTopLeaderboard(limit);
        if (entries.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntry e = entries.get(i);
            if (i > 0) {
                sb.append(";");
            }
            sb.append(e.username).append(",").append(e.wins).append(",").append(e.gamesPlayed);
        }
        return sb.toString();
    }

    private void loadFromFile() {
        if (!Files.exists(storageFile)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(storageFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null || line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|", 3);
                if (parts.length == 3 && isEligibleUser(parts[0])) {
                    try {
                        int wins = Integer.parseInt(parts[1].trim());
                        int games = Integer.parseInt(parts[2].trim());
                        statsMap.put(parts[0], new PlayerStats(wins, games));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: could not load persisted stats from " + storageFile + ": " + e.getMessage());
        }
    }

    private void saveToFile() {
        if (storageFile == null) {
            return;
        }
        try {
            Path parent = storageFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, PlayerStats> entry : statsMap.entrySet()) {
                PlayerStats s = entry.getValue();
                sb.append(entry.getKey()).append("|")
                        .append(s.wins).append("|")
                        .append(s.gamesPlayed).append(System.lineSeparator());
            }
            Files.writeString(storageFile, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Warning: could not persist stats to " + storageFile + ": " + e.getMessage());
        }
    }
}
