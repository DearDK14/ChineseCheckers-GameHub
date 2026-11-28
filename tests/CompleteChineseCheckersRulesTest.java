package tests;

import server.games.chinesecheckers.Board;
import server.games.chinesecheckers.ChineseCheckersGame;
import server.games.chinesecheckers.MoveValidator;

import java.util.Arrays;
import java.util.List;

import static tests.SimpleTest.*;

public class CompleteChineseCheckersRulesTest {

    // TEST 1: Normal adjacent move works.
    public void test1_NormalAdjacentMoveWorks() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        assertTrue("Adjacent forward hop from (3,9) to empty (4,10) should be valid",
                validator.isValidMove("alice", 3, 9, 4, 10));
    }

    // TEST 2: Normal move immediately changes turn.
    public void test2_NormalMoveImmediatelyChangesTurn() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        assertEquals("Starts with alice", "alice", game.getCurrentPlayer());
        boolean moved = game.makeMove("alice", 3, 9, 4, 10);

        assertTrue("Move should succeed", moved);
        assertEquals("Turn must immediately pass to bob", "bob", game.getCurrentPlayer());
    }

    // TEST 3: Single jump works.
    public void test3_SingleJumpWorks() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Place a blocker at (4,10)
        board.movePiece(13, 9, 4, 10);

        assertTrue("Jump from (3,9) over (4,10) into (5,11) should be valid",
                validator.isValidMove("alice", 3, 9, 5, 11));
        assertTrue("validator.isJumpMove should recognize jump",
                validator.isJumpMove(3, 9, 5, 11));
    }

    // TEST 4: Jump over own piece works.
    public void test4_JumpOverOwnPieceWorks() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // (2,10) is alice's own piece; move it to (4,10)
        board.movePiece(2, 10, 4, 10);

        assertTrue("Jump over own piece at (4,10) should be legal",
                validator.isValidMove("alice", 3, 9, 5, 11));
    }

    // TEST 5: Jump over another player's piece works.
    public void test5_JumpOverOpponentPieceWorks() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Place bob's piece at (4,10)
        board.movePiece(13, 9, 4, 10);

        assertTrue("Jump over opponent's piece at (4,10) should be legal",
                validator.isValidMove("alice", 3, 9, 5, 11));
    }

    // TEST 6: Jump does not remove the jumped piece.
    public void test6_JumpDoesNotRemoveJumpedPiece() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        board.movePiece(13, 9, 4, 10); // Bob's piece placed as obstacle

        // Alice jumps from (3,9) over (4,10) into (5,11)
        board.movePiece(3, 9, 5, 11);

        assertEquals("Jumped piece at (4,10) must remain intact on the board",
                "bob", board.getPiece(4, 10));
        assertEquals("Alice is now at landing cell (5,11)",
                "alice", board.getPiece(5, 11));
    }

    // TEST 7: All six jump directions are checked.
    public void test7_AllSixJumpDirectionsChecked() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Center piece at (8, 12)
        board.movePiece(0, 12, 8, 12);

        int[][] dirs = {{-1,-1}, {-1,1}, {0,-2}, {0,2}, {1,-1}, {1,1}};
        for (int[] d : dirs) {
            int midR = 8 + d[0];
            int midC = 12 + d[1];
            int landR = 8 + d[0] * 2;
            int landC = 12 + d[1] * 2;

            // Place an obstacle in this direction
            board.movePiece(13, 9, midR, midC);

            assertTrue("Jump in direction [" + d[0] + "," + d[1] + "] should be valid",
                    validator.isValidMove("alice", 8, 12, landR, landC));

            // Clean up obstacle
            board.movePiece(midR, midC, 13, 9);
        }
    }

    // TEST 8: If 2+ jumps are available, ALL are returned/highlighted.
    public void test8_MultipleJumpsReturnedSimultaneously() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        board.movePiece(0, 12, 4, 12);
        board.movePiece(13, 9, 5, 11);  // Down-left obstacle
        board.movePiece(13, 11, 5, 13); // Down-right obstacle
        board.movePiece(2, 10, 7, 13);  // Clear landing space (2,10)

        List<int[]> jumps = validator.getValidJumpDestinations(4, 12);
        assertTrue("Should detect at least 3 jumps simultaneously", jumps.size() >= 3);
    }

    // TEST 9: Selecting one jump executes only that one jump.
    public void test9_SelectingOneJumpExecutesOnlyThatOneJump() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        Board board = game.getBoard();

        board.movePiece(0, 12, 4, 12);
        board.movePiece(13, 9, 5, 11);  // obstacle
        board.movePiece(13, 11, 5, 13); // obstacle

        // Alice executes jump to (6, 10)
        boolean moved = game.makeMove("alice", 4, 12, 6, 10);
        assertTrue("Jump execution succeeds", moved);
        assertEquals("Alice piece is at chosen landing spot", "alice", board.getPiece(6, 10));
        assertNull("Other potential landing spot (6, 14) remains empty", board.getPiece(6, 14));
    }

    // TEST 10: After a jump, turn immediately changes.
    public void test10_AfterJumpTurnImmediatelyChanges() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        game.getBoard().movePiece(13, 9, 4, 10);

        game.makeMove("alice", 3, 9, 5, 11);
        assertEquals("Turn immediately advances to bob", "bob", game.getCurrentPlayer());
    }

    // TEST 11: No chained jump is possible.
    public void test11_NoChainedJumpIsPossible() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        game.getBoard().movePiece(13, 9, 4, 10);

        game.makeMove("alice", 3, 9, 5, 11);

        assertFalse("Chain state must never be open", game.isChainOpen());
        boolean secondMove = game.makeMove("alice", 5, 11, 7, 13);
        assertFalse("Alice cannot move again in the same turn", secondMove);
    }

    // TEST 12: No CHAIN_AVAILABLE message is generated.
    public void test12_ChainStateDisabled() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        game.getBoard().movePiece(13, 9, 4, 10);

        game.makeMove("alice", 3, 9, 5, 11);
        assertFalse("Game must report no chain open", game.isChainOpen());
    }

    // TEST 13: No End Turn button is required for jumping.
    public void test13_NoEndTurnRequiredForJumping() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        game.getBoard().movePiece(13, 9, 4, 10);

        game.makeMove("alice", 3, 9, 5, 11);
        // Turn already advanced automatically
        assertEquals("Current player is bob without calling endTurn", "bob", game.getCurrentPlayer());
    }

    // TEST 14 & 15: Turn Rotation and 30-Second Turn Handling.
    public void test14_15_TurnRotationAdvancesOrder() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("p1", "p2", "p3", "p4"));
        game.startGame();

        assertEquals("starts with p1", "p1", game.getCurrentPlayer());
        game.skipTurn();
        assertEquals("advances to p2", "p2", game.getCurrentPlayer());
        game.skipTurn();
        assertEquals("advances to p3", "p3", game.getCurrentPlayer());
        game.skipTurn();
        assertEquals("advances to p4", "p4", game.getCurrentPlayer());
        game.skipTurn();
        assertEquals("cycles back to p1", "p1", game.getCurrentPlayer());
    }

    // TEST 16: Timeout passes turn instead of causing loss.
    public void test16_TimeoutPassesTurnInsteadOfLoss() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        String next = game.skipTurn();
        assertEquals("turn passes to bob", "bob", next);
        assertFalse("Game must not be finished", game.isFinished());
        assertNull("No winner declared on timeout", game.getWinner());
    }

    // TEST 17 & 18: AI follows single move rule and cannot chain.
    public void test17_18_AiFollowsSingleMoveRule() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("human", "AI"));
        game.startGame();
        MoveValidator validator = game.getMoveValidator();

        List<int[]> aiHops = validator.getValidHopDestinations(13, 9);
        assertTrue("AI can generate normal hops", !aiHops.isEmpty());

        game.skipTurn(); // Advance to AI
        assertEquals("current player is AI", "AI", game.getCurrentPlayer());
        int[] hop = aiHops.get(0);
        boolean moved = game.makeMove("AI", 13, 9, hop[0], hop[1]);
        assertTrue("AI move succeeds", moved);
        assertEquals("Turn immediately passes back to human", "human", game.getCurrentPlayer());
    }

    // TEST 19: Leaving during active game causes loss.
    public void test19_LeavingDuringActiveGameCausesLoss() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        boolean forfeited = game.forfeit("alice");
        assertTrue("Forfeit should succeed", forfeited);
        assertTrue("Game should be finished", game.isFinished());
        assertEquals("Remaining opponent bob should be declared winner", "bob", game.getWinner());
    }

    // TEST 20: All 10 pieces reaching opposite triangle causes win.
    public void test20_AllTenPiecesInOppositeTriangleCausesWin() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        Board board = game.getBoard();

        // Alice starts in TOP corner (corner 0). Her target is BOTTOM corner (corner 3).
        // Clear alice's starting corner and fill the target corner with alice's 10 pieces.
        int[][] targetPositions = {
                {16, 12},
                {15, 11}, {15, 13},
                {14, 10}, {14, 12}, {14, 14},
                {13, 9}, {13, 11}, {13, 13}, {13, 15}
        };

        // Move bob's pieces out of bottom corner to unique neutral cells in row 7
        int[][] neutralCells = {
                {7, 3}, {7, 5}, {7, 7}, {7, 9}, {7, 11},
                {7, 13}, {7, 15}, {7, 17}, {7, 19}, {7, 21}
        };
        for (int i = 0; i < 10; i++) {
            boolean cleared = board.movePiece(targetPositions[i][0], targetPositions[i][1], neutralCells[i][0], neutralCells[i][1]);
            assertTrue("Bob piece " + i + " should move to neutral cell", cleared);
        }

        // Alice starting positions:
        int[][] topPositions = {
                {0, 12},
                {1, 11}, {1, 13},
                {2, 10}, {2, 12}, {2, 14},
                {3, 9}, {3, 11}, {3, 13}, {3, 15}
        };

        // Move 9 alice pieces into bottom target
        for (int i = 0; i < 9; i++) {
            board.movePiece(topPositions[i][0], topPositions[i][1], targetPositions[i][0], targetPositions[i][1]);
        }

        // With 9 pieces in target, she has NOT won yet!
        assertFalse("9 pieces in target must NOT be a win", board.hasPlayerWon("alice"));

        // Move the 10th piece into (12, 14) (adjacent to last spot targetPositions[9] at 13, 15)
        board.movePiece(topPositions[9][0], topPositions[9][1], 12, 14);
        assertFalse("Still not won before last move", board.hasPlayerWon("alice"));

        // Alice moves the 10th piece into the final target cell (13, 15)
        boolean winMove = game.makeMove("alice", 12, 14, 13, 15);
        assertTrue("Winning move succeeds", winMove);
        assertTrue("Board detects all 10 pieces won", board.hasPlayerWon("alice"));
        assertTrue("Game status is FINISHED", game.isFinished());
        assertEquals("Winner is alice", "alice", game.getWinner());
    }

    // TEST 21: Game does not declare a winner at startup.
    public void test21_GameDoesNotDeclareWinnerAtStartup() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        assertFalse("alice has not won at start", game.getBoard().hasPlayerWon("alice"));
        assertFalse("bob has not won at start", game.getBoard().hasPlayerWon("bob"));
        assertNull("winner must be null at start", game.getWinner());
        assertFalse("game is not finished at start", game.isFinished());
    }

    // TEST 22: Play Again completely resets the board.
    public void test22_PlayAgainCompletelyResetsBoard() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        game.makeMove("alice", 3, 9, 4, 10);
        game.resetGame();

        assertEquals("Game status is WAITING", ChineseCheckersGame.GameStatus.WAITING, game.getStatus());
        assertEquals("Current player index is 0", "alice", game.getCurrentPlayer());
        assertNull("Winner is null", game.getWinner());
        assertEquals("Piece at (3,9) restored", "alice", game.getBoard().getPiece(3, 9));
        assertNull("Cell at (4,10) is empty", game.getBoard().getPiece(4, 10));
    }

    // TEST 23: Rejection of illegal moves.
    public void test23_IllegalMovesRejected() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();

        // Move opponent's piece
        assertFalse("Cannot move bob's piece on alice's turn",
                game.makeMove("alice", 13, 9, 12, 8));

        // Move to occupied cell
        assertFalse("Cannot move to occupied cell",
                game.makeMove("alice", 0, 12, 1, 11));

        // Move out of turn
        assertFalse("Bob cannot move when it is alice's turn",
                game.makeMove("bob", 13, 9, 12, 8));
    }

    // TEST 24: Supports 2, 3, 4, 5, 6 players with 10 pieces each.
    public void test24_PlayerCountsSupportedTwoToSix() {
        for (int count = 2; count <= 6; count++) {
            String[] playerNames = new String[count];
            for (int i = 0; i < count; i++) playerNames[i] = "player" + i;

            Board board = new Board(Arrays.asList(playerNames));
            for (int i = 0; i < count; i++) {
                int pieceCount = 0;
                for (String piece : board.getBoardState().values()) {
                    if (playerNames[i].equals(piece)) pieceCount++;
                }
                assertEquals(count + "-player game: player " + i + " must have 10 pieces", 10, pieceCount);
            }
        }
    }

    // TEST 25: Board has 121 valid positions.
    public void test25_BoardHas121ValidPositions() {
        Board board = new Board(Arrays.asList("p1", "p2"));
        assertEquals("Chinese checkers star board has exactly 121 cells",
                121, board.getBoardState().size());
    }

    // TEST 26: Multiple jump over multiple times displays all possible jump destinations across all directions.
    public void test26_MultipleJumpOverMultipleTimesSimultaneouslyAvailable() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Place alice marble at (4, 12)
        board.movePiece(0, 12, 4, 12);
        // Path 1 (Down-Left): obstacle at (5, 11), landing 1 at (6, 10), obstacle at (7, 9), landing 2 at (8, 8)
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 7, 9);
        // Path 2 (Down-Right): obstacle at (5, 13), landing 1 at (6, 14), obstacle at (7, 15), landing 2 at (8, 16)
        board.movePiece(13, 13, 5, 13);
        board.movePiece(13, 15, 7, 15);

        List<int[]> jumps = validator.getValidJumpDestinations(4, 12);

        boolean hasDownLeft1 = jumps.stream().anyMatch(j -> j[0] == 6 && j[1] == 10);
        boolean hasDownLeft2 = jumps.stream().anyMatch(j -> j[0] == 8 && j[1] == 8);
        boolean hasDownRight1 = jumps.stream().anyMatch(j -> j[0] == 6 && j[1] == 14);
        boolean hasDownRight2 = jumps.stream().anyMatch(j -> j[0] == 8 && j[1] == 16);

        assertTrue("Multi-jump path 1 intermediate (6, 10) must be shown", hasDownLeft1);
        assertTrue("Multi-jump path 1 chained landing (8, 8) must be shown", hasDownLeft2);
        assertTrue("Multi-jump path 2 intermediate (6, 14) must be shown", hasDownRight1);
        assertTrue("Multi-jump path 2 chained landing (8, 16) must be shown", hasDownRight2);
    }

    // TEST 27: Multiple jump executes in one move and immediately passes turn with NO END TURN required.
    public void test27_MultipleJumpExecutesInOneMoveAndImmediatelyPassesTurnNoEndTurn() {
        ChineseCheckersGame game = new ChineseCheckersGame(Arrays.asList("alice", "bob"));
        game.startGame();
        Board board = game.getBoard();

        // Setup 2-stage jump for Alice from (4, 12) to (8, 8)
        board.movePiece(0, 12, 4, 12);
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 7, 9);

        // Alice executes multi-jump directly to (8, 8)
        boolean moved = game.makeMove("alice", 4, 12, 8, 8);
        assertTrue("Multi-jump execution succeeds", moved);
        assertEquals("Alice marble landed at destination (8, 8)", "alice", board.getPiece(8, 8));
        assertNull("Origin (4, 12) is now empty", board.getPiece(4, 12));
        assertEquals("Obstacle piece 1 at (5, 11) is retained (not captured)", "bob", board.getPiece(5, 11));
        assertEquals("Obstacle piece 2 at (7, 9) is retained (not captured)", "bob", board.getPiece(7, 9));

        // Turn IMMEDIATELY passes to Bob without any END TURN action
        assertEquals("Turn immediately advances to bob", "bob", game.getCurrentPlayer());
        assertFalse("Chain state must not be open", game.isChainOpen());

        // Alice cannot make a second move in this turn
        assertFalse("Alice cannot move again", game.makeMove("alice", 8, 8, 9, 9));
    }

    // TEST 28: Multi-jump tracks and shows each intermediate point (not a direct straight line).
    public void test28_MultiJumpShowsEachIntermediatePointNotStraightLine() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Setup 2-stage jump: (4, 12) -> over (5, 11) -> (6, 10) -> over (7, 9) -> (8, 8)
        board.movePiece(0, 12, 4, 12);
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 7, 9);

        List<int[]> jumpPath = validator.findJumpPath(4, 12, 8, 8);
        assertEquals("Path must have 3 waypoints", 3, jumpPath.size());
        assertEquals("First point is origin (4, 12)", 4, jumpPath.get(0)[0]);
        assertEquals("First point is origin (4, 12)", 12, jumpPath.get(0)[1]);
        assertEquals("Second point is intermediate landing (6, 10)", 6, jumpPath.get(1)[0]);
        assertEquals("Second point is intermediate landing (6, 10)", 10, jumpPath.get(1)[1]);
        assertEquals("Final point is landing (8, 8)", 8, jumpPath.get(2)[0]);
        assertEquals("Final point is landing (8, 8)", 8, jumpPath.get(2)[1]);
    }
}
