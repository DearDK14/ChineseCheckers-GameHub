package tests;

import server.stats.StatsManager;
import server.stats.StatsManager.LeaderboardEntry;
import server.stats.StatsManager.PlayerStats;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static tests.SimpleTest.*;

public class StatsManagerTest {

    public void testRecordMatchUpdatesWinnerAndParticipants() {
        StatsManager stats = new StatsManager();

        stats.recordMatch(Arrays.asList("alice_1", "bob_2"), "alice_1");
        stats.recordMatch(Arrays.asList("alice_1", "bob_2"), "bob_2");
        stats.recordMatch(Arrays.asList("alice_1", "bob_2"), "alice_1");

        PlayerStats alice = stats.getStats("alice_1");
        PlayerStats bob = stats.getStats("bob_2");

        assertEquals("alice wins should be 2", 2, alice.wins);
        assertEquals("alice gamesPlayed should be 3", 3, alice.gamesPlayed);
        assertEquals("alice losses should be 1", 1, alice.getLosses());
        assertEquals("alice XP should be 2*50 + 15", 115, alice.xp);
        assertEquals("alice level should be 2", 2, alice.getLevel());
        assertTrue("alice ELO should rise above 1000", alice.elo > StatsManager.DEFAULT_ELO);
        assertTrue("alice should unlock First Victory", alice.getUnlockedAchievements().contains("First Victory"));

        assertEquals("bob wins should be 1", 1, bob.wins);
        assertEquals("bob gamesPlayed should be 3", 3, bob.gamesPlayed);
        assertTrue("bob ELO should drop below 1000", bob.elo < StatsManager.DEFAULT_ELO);
        assertEquals("bob tier should be Bronze", "Bronze", bob.getTier());

        List<LeaderboardEntry> board = stats.getTopLeaderboard(10);
        assertEquals("leaderboard should have 2 entries", 2, board.size());
        assertEquals("alice should rank first", "alice_1", board.get(0).username);
    }

    public void testGuestsAreExcludedFromStatsAndLeaderboard() {
        StatsManager stats = new StatsManager();

        stats.recordMatch(Arrays.asList("Guest_123456", "carol_3"), "Guest_123456");

        PlayerStats guest = stats.getStats("Guest_123456");
        PlayerStats carol = stats.getStats("carol_3");

        assertEquals("guest wins should remain 0", 0, guest.wins);
        assertEquals("guest games should remain 0", 0, guest.gamesPlayed);
        assertEquals("carol games should be 1", 1, carol.gamesPlayed);
        assertEquals("carol wins should be 0", 0, carol.wins);
        assertEquals("leaderboard should exclude guests", 1, stats.getTopLeaderboard(10).size());
    }

    public void testPersistenceAcrossRestarts() throws Exception {
        Path tempFile = Files.createTempFile("cc-stats-", ".db");
        try {
            StatsManager first = new StatsManager(tempFile);
            first.recordMatch(Arrays.asList("dave_4", "erin_5"), "erin_5");

            StatsManager restarted = new StatsManager(tempFile);
            PlayerStats erin = restarted.getStats("erin_5");
            PlayerStats dave = restarted.getStats("dave_4");

            assertEquals("persisted erin wins", 1, erin.wins);
            assertEquals("persisted erin games", 1, erin.gamesPlayed);
            assertEquals("persisted erin elo", 1016, erin.elo);
            assertEquals("persisted erin xp", 50, erin.xp);
            assertEquals("persisted dave wins", 0, dave.wins);
            assertEquals("persisted dave games", 1, dave.gamesPlayed);
            assertEquals("persisted dave elo", 984, dave.elo);
            assertEquals("leaderboard payload format", "erin_5,1,1,1016,Silver;dave_4,0,1,984,Bronze",
                    restarted.formatLeaderboardPayload(10));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
