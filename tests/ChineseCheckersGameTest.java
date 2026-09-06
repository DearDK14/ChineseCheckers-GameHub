package tests;

import server.games.chinesecheckers.Board;
import server.games.chinesecheckers.ChineseCheckersGame;

import java.util.Arrays;
import java.util.List;

import static tests.SimpleTest.*;

public class ChineseCheckersGameTest {

    public void testFirstMoveDoesNotFalselyEndTheGame() {

        ChineseCheckersGame game = newGame();
        game.startGame();

        boolean moved = game.makeMove("alice", 3, 9, 4, 10);

        assertTrue("expected the first move to be legal", moved);
        assertFalse("game should not be finished after a single move", game.isFinished());
        assertEquals("turn should pass to bob", "bob", game.getCurrentPlayer());
    }

    public void testSingleJumpImmediatelyAdvancesTurn() {
        ChineseCheckersGame game = newGame();
        game.startGame();
        Board board = game.getBoard();

        // Place a blocker piece so alice's (3,9) piece has a jump available
        board.movePiece(13, 9, 4, 10);

        boolean jump = game.makeMove("alice", 3, 9, 5, 11);
        assertTrue("jump should succeed", jump);
        assertFalse("chain should NOT be open after jump", game.isChainOpen());
        assertEquals("turn should immediately pass to bob", "bob", game.getCurrentPlayer());
    }

    public void testNoOpenChainAfterJumpMove() {
        ChineseCheckersGame game = newGame();
        game.startGame();
        Board board = game.getBoard();

        board.movePiece(13, 9, 4, 10);

        game.makeMove("alice", 3, 9, 5, 11);
        assertFalse("chain should never be open under single-jump rule", game.isChainOpen());
        assertEquals("turn should immediately pass to bob", "bob", game.getCurrentPlayer());
    }

    public void testEndTurnFailsWithNoOpenChain() {

        ChineseCheckersGame game = newGame();
        game.startGame();

        boolean ended = game.endTurn("alice");

        assertFalse("endTurn should fail when there's no jump chain open", ended);
    }

    public void testMoveOutOfTurnIsRejected() {

        ChineseCheckersGame game = newGame();
        game.startGame();

        boolean moved = game.makeMove("bob", 13, 9, 12, 8);

        assertFalse("bob should not be able to move on alice's turn", moved);
        assertEquals("current player should remain alice", "alice", game.getCurrentPlayer());
    }

    public void testConstructorRejectsInvalidPlayerCounts() {

        boolean threwTooFew = false;
        try {
            new ChineseCheckersGame(Arrays.asList("solo"));
        } catch (IllegalArgumentException e) {
            threwTooFew = true;
        }
        assertTrue("should reject a single player", threwTooFew);

        boolean threwTooMany = false;
        try {
            new ChineseCheckersGame(Arrays.asList("a","b","c","d","e","f","g"));
        } catch (IllegalArgumentException e) {
            threwTooMany = true;
        }
        assertTrue("should reject 7 players", threwTooMany);
    }

    public void testResetGameRestoresBoardAndStatus() {
        ChineseCheckersGame game = newGame();
        game.startGame();

        game.makeMove("alice", 3, 9, 4, 10);
        assertEquals("bob's turn", "bob", game.getCurrentPlayer());

        game.resetGame();

        assertEquals("status should be WAITING", ChineseCheckersGame.GameStatus.WAITING, game.getStatus());
        assertEquals("current player index reset to 0 (alice)", "alice", game.getCurrentPlayer());
        assertEquals("4,10 should be null after reset", null, game.getBoard().getPiece(4, 10));
        assertEquals("3,9 should have alice again", "alice", game.getBoard().getPiece(3, 9));
    }

    public void testSkipTurnAdvancesCurrentPlayer() {
        ChineseCheckersGame game = newGame();
        game.startGame();

        assertEquals("alice starts", "alice", game.getCurrentPlayer());

        String next = game.skipTurn();
        assertEquals("turn passes to bob on skip/timeout", "bob", next);
        assertEquals("bob is current player", "bob", game.getCurrentPlayer());
        assertFalse("game is not finished after timeout", game.isFinished());

        // Skip again passes back to alice
        String next2 = game.skipTurn();
        assertEquals("turn passes back to alice", "alice", next2);
        assertEquals("alice is current player", "alice", game.getCurrentPlayer());
    }

    private ChineseCheckersGame newGame() {
        List<String> players = Arrays.asList("alice", "bob");
        return new ChineseCheckersGame(players);
    }
}
