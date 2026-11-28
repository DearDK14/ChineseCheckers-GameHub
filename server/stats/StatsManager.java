package server.stats;

import server.authentication.AuthManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks persistent player match statistics (wins, games played, ELO rating, XP,
 * competitive rank tier, and unlocked achievements) and builds ranked leaderboard snapshots
 * for verified player accounts.
 */
public class StatsManager {

    public static final int DEFAULT_ELO = 1000;
    public static final int MIN_ELO = 100;
    private static final double ELO_K_FACTOR = 32.0;

    public static class PlayerStats {
        public final int wins;
        public final int gamesPlayed;
        public final int elo;
        public final int xp;

        public PlayerStats(int wins, int gamesPlayed) {
            this(wins, gamesPlayed, DEFAULT_ELO, 0);
        }

        public PlayerStats(int wins, int gamesPlayed, int elo, int xp) {
            this.wins = Math.max(0, wins);
            this.gamesPlayed = Math.max(this.wins, gamesPlayed);
            this.elo = Math.max(MIN_ELO, elo);
            this.xp = Math.max(0, xp);
        }

        public int getLosses() {
            return Math.max(0, gamesPlayed - wins);
        }

        public int getWinRatePercent() {
            if (gamesPlayed <= 0) {
                return 0;
            }
            return (int) Math.round((wins * 100.0) / gamesPlayed);
        }

        public int getLevel() {
            return 1 + (xp / 100);
        }

        public int getXpIntoLevel() {
            return xp % 100;
        }

        public String getTier() {
            return tierForElo(elo);
        }

        public List<String> getUnlockedAchievements() {
            List<String> list = new ArrayList<>();
            if (wins >= 1) {
                list.add("First Victory");
            }
            if (wins >= 5) {
                list.add("5 Wins Club");
            }
            if (gamesPlayed >= 10) {
                list.add("10 Games Veteran");
            }
            if (elo >= 1080) {
                list.add("Gold Contender");
            }
            if (elo >= 1180) {
                list.add("Platinum Strategist");
            }
            if (elo >= 1300) {
                list.add("Diamond Master");
            }
            if (list.isEmpty()) {
                list.add("Rookie Explorer");
            }
            return list;
        }

        public String formatAchievementsCsv() {
            return String.join(",", getUnlockedAchievements());
        }
    }

    public static class LeaderboardEntry {
        public final String username;
        public final int wins;
        public final int gamesPlayed;
        public final int elo;
        public final int xp;

        public LeaderboardEntry(String username, int wins, int gamesPlayed) {
            this(username, wins, gamesPlayed, DEFAULT_ELO, 0);
        }

        public LeaderboardEntry(String username, int wins, int gamesPlayed, int elo, int xp) {
            this.username = username;
            this.wins = Math.max(0, wins);
            this.gamesPlayed = Math.max(this.wins, gamesPlayed);
            this.elo = Math.max(MIN_ELO, elo);
            this.xp = Math.max(0, xp);
        }

        public int getWinRatePercent() {
            if (gamesPlayed <= 0) {
                return 0;
            }
            return (int) Math.round((wins * 100.0) / gamesPlayed);
        }

        public String getTier() {
            return tierForElo(elo);
        }

        public int getLevel() {
            return 1 + (xp / 100);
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

    public static String tierForElo(int elo) {
        if (elo >= 1300) {
            return "Diamond";
        }
        if (elo >= 1180) {
            return "Platinum";
        }
        if (elo >= 1080) {
            return "Gold";
        }
        if (elo >= 1000) {
            return "Silver";
        }
        return "Bronze";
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

        // Snapshot current stats first so ELO deltas use pre-match ratings symmetrically.
        Map<String, PlayerStats> snapshot = new HashMap<>();
        for (String player : uniquePlayers) {
            snapshot.put(player, statsMap.getOrDefault(player, new PlayerStats(0, 0)));
        }

        for (String player : uniquePlayers) {
            PlayerStats current = snapshot.get(player);
            boolean isWinner = hasEligibleWinner && player.equals(winner);
            int nextWins = current.wins + (isWinner ? 1 : 0);
            int nextGames = current.gamesPlayed + 1;
            int nextXp = current.xp + (isWinner ? 50 : 15);
            int nextElo = current.elo;

            if (hasEligibleWinner && uniquePlayers.size() >= 2) {
                double oppSum = 0.0;
                int oppCount = 0;
                for (String opp : uniquePlayers) {
                    if (!opp.equals(player)) {
                        oppSum += snapshot.get(opp).elo;
                        oppCount++;
                    }
                }
                double avgOppElo = oppSum / oppCount;
                double expected = 1.0 / (1.0 + Math.pow(10.0, (avgOppElo - current.elo) / 400.0));
                int delta = (int) Math.round(ELO_K_FACTOR * ((isWinner ? 1.0 : 0.0) - expected));
                if (isWinner && delta < 1) {
                    delta = 1;
                }
                nextElo = Math.max(MIN_ELO, current.elo + delta);
            } else if (isWinner) {
                nextElo = current.elo + 16;
            }

            statsMap.put(player, new PlayerStats(nextWins, nextGames, nextElo, nextXp));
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
            PlayerStats s = e.getValue();
            entries.add(new LeaderboardEntry(e.getKey(), s.wins, s.gamesPlayed, s.elo, s.xp));
        }
        entries.sort(Comparator
                .comparingInt((LeaderboardEntry e) -> e.elo).reversed()
                .thenComparing(Comparator.comparingInt((LeaderboardEntry e) -> e.wins).reversed())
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
            sb.append(e.username).append(",")
                    .append(e.wins).append(",")
                    .append(e.gamesPlayed).append(",")
                    .append(e.elo).append(",")
                    .append(e.getTier());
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
                String[] parts = line.split("\\|");
                if (parts.length >= 3 && isEligibleUser(parts[0])) {
                    try {
                        int wins = Integer.parseInt(parts[1].trim());
                        int games = Integer.parseInt(parts[2].trim());
                        int elo = parts.length >= 4 ? Integer.parseInt(parts[3].trim()) : DEFAULT_ELO;
                        int xp = parts.length >= 5 ? Integer.parseInt(parts[4].trim()) : (wins * 50 + Math.max(0, games - wins) * 15);
                        statsMap.put(parts[0], new PlayerStats(wins, games, elo, xp));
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
                        .append(s.gamesPlayed).append("|")
                        .append(s.elo).append("|")
                        .append(s.xp).append(System.lineSeparator());
            }
            Files.writeString(storageFile, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Warning: could not persist stats to " + storageFile + ": " + e.getMessage());
        }
    }
}
