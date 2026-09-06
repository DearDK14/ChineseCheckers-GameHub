package tests;

import server.games.chinesecheckers.Board;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static tests.SimpleTest.*;

public class BoardTest {

    public void testBoardHas121ValidCellsForEveryPlayerCount() {

        for (int n = 2; n <= 6; n++) {

            List<String> players = playersNamed(n);
            Board board = new Board(players);

            long total = board.getBoardState().size();

            assertEquals(n + "-player board total cell count", 121L, total);
        }
    }

    public void testEachPlayerGetsExactlyTenPieces() {

        for (int n = 2; n <= 6; n++) {

            List<String> players = playersNamed(n);
            Board board = new Board(players);

            long occupied = board.getBoardState().values().stream()
                    .filter(v -> v != null)
                    .count();

            assertEquals(n + "-player occupied cell count", (long) (n * 10), occupied);
        }
    }

    public void testStartingCornersAreDisjointAcrossAllPlayers() {

        List<String> players = playersNamed(6);
        Board board = new Board(players);

        // Every occupied cell should belong to exactly one player --
        // if getBoardState() ever returned fewer than 60 occupied
        // cells for 6 players, two corners overlapped.
        long occupied = board.getBoardState().values().stream()
                .filter(v -> v != null)
                .count();

        assertEquals("6-player occupied count (would be <60 if corners overlapped)", 60L, occupied);
    }

    public void testNoFalseWinRightAfterGameStart() {

        Board board = new Board(Arrays.asList("alice", "bob"));

        // Fresh board: nobody has moved anywhere near the opposite
        // corner yet.
        assertFalse("alice should not be reported as won at game start", board.hasPlayerWon("alice"));
        assertFalse("bob should not be reported as won at game start", board.hasPlayerWon("bob"));
    }

    public void testWinConditionRequiresOppositeCorner() {

        Board board = new Board(Arrays.asList("alice", "bob"));

        int[][] top = {{0,12},{1,11},{1,13},{2,10},{2,12},{2,14},{3,9},{3,11},{3,13},{3,15}};
        int[][] bottom = {{16,12},{15,11},{15,13},{14,10},{14,12},{14,14},{13,9},{13,11},{13,13},{13,15}};
        int[][] neutral = {{6,2},{6,4},{6,6},{6,8},{6,10},{6,12},{6,14},{6,16},{6,18},{6,20}};

        for (int i = 0; i < bottom.length; i++) {
            board.movePiece(bottom[i][0], bottom[i][1], neutral[i][0], neutral[i][1]);
        }

        for (int i = 0; i < 9; i++) {
            board.movePiece(top[i][0], top[i][1], bottom[i][0], bottom[i][1]);
        }

        assertFalse("alice should not have won with 1 piece still at home",
                board.hasPlayerWon("alice"));

        board.movePiece(top[9][0], top[9][1], bottom[9][0], bottom[9][1]);

        assertTrue("alice should have won with all 10 pieces in bob's corner",
                board.hasPlayerWon("alice"));

        assertFalse("bob should not be reported as won just because alice occupies his corner",
                board.hasPlayerWon("bob"));
    }

    public void testFivePlayerBoardRejectsSevenPlayers() {

        boolean threw = false;

        try {
            new Board(playersNamed(7));
        } catch (IllegalArgumentException e) {
            threw = true;
        }

        assertTrue("Board should reject player counts above 6", threw);
    }

    public void testBoardRejectsSinglePlayer() {

        boolean threw = false;

        try {
            new Board(playersNamed(1));
        } catch (IllegalArgumentException e) {
            threw = true;
        }

        assertTrue("Board should reject fewer than 2 players", threw);
    }

    public void testBoardResetRestoresAllPieces() {
        List<String> players = Arrays.asList("alice", "bob");
        Board board = new Board(players);

        // Move a piece
        board.movePiece(3, 9, 4, 10);
        assertEquals("alice should be at 4,10", "alice", board.getPiece(4, 10));

        // Reset the board
        board.reset();

        // Check pieces returned to starting positions and 4,10 is null
        assertEquals("4,10 should be null after reset", null, board.getPiece(4, 10));
        assertEquals("3,9 should have alice again", "alice", board.getPiece(3, 9));
        long occupied = board.getBoardState().values().stream()
                .filter(v -> v != null)
                .count();
        assertEquals("should have exactly 20 occupied cells after reset", 20L, occupied);
    }

    private List<String> playersNamed(int n) {
        List<String> players = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            players.add("player" + i);
        }
        return players;
    }
}
