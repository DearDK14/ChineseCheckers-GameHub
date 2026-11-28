package tests;

import server.games.chinesecheckers.Board;
import server.games.chinesecheckers.ChineseCheckersGame;
import server.games.chinesecheckers.MoveValidator;

import java.util.Arrays;
import java.util.List;

import static tests.SimpleTest.*;

public class MoveValidatorTest {

    public void testNormalHopToEmptyAdjacentCellIsValid() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        assertTrue("hop from (3,9) to empty (4,10) should be valid",
                validator.isValidMove("alice", 3, 9, 4, 10));
    }

    public void testCannotMoveOpponentsPiece() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        assertFalse("alice should not be able to move bob's piece",
                validator.isValidMove("alice", 13, 9, 12, 8));
    }

    public void testCannotMoveToOccupiedCell() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // (1,11) and (1,13) are both alice's own pieces at game start.
        assertFalse("cannot move onto an already-occupied cell",
                validator.isValidMove("alice", 0, 12, 1, 11));
    }

    public void testJumpOverAdjacentPieceIntoEmptyCellIsValid() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Move a bob piece into a blocker position ahead of alice's (3,9) piece.
        board.movePiece(13, 9, 4, 10);

        assertTrue("jump over the blocker at (4,10) landing on empty (5,11) should be valid",
                validator.isValidMove("alice", 3, 9, 5, 11));

        assertTrue("MoveValidator.isJumpMove should recognize this as a jump",
                validator.isJumpMove(3, 9, 5, 11));
    }

    public void testCannotJumpOverEmptyCell() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // (4,10) and (5,11) are both empty at game start -- nothing to jump over.
        assertFalse("cannot jump over an empty cell",
                validator.isValidMove("alice", 3, 9, 5, 11));
    }

    public void testCannotMoveToInvalidBoardPosition() {

        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        assertFalse("cannot move to an off-board cell",
                validator.isValidMove("alice", 3, 9, 3, 30));
    }

    public void testGetAllValidJumpDestinationsDetectsAllOptionsSimultaneously() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Place alice's piece at (4, 12)
        board.movePiece(0, 12, 4, 12);

        // Place 3 pieces in 3 different directions around (4, 12):
        // 1. Up-Left {-1, -1} -> middle (3, 11), landing (2, 10)
        // 2. Down-Left {1, -1} -> middle (5, 11), landing (6, 10)
        // 3. Down-Right {1, 1} -> middle (5, 13), landing (6, 14)
        // (3, 11) already has an alice piece at game start!
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 5, 13);

        // Ensure landing spot (2, 10) is clear
        board.movePiece(2, 10, 7, 13);

        List<int[]> jumps = validator.getValidJumpDestinations(4, 12);

        // All 3 jump options must be detected simultaneously (plus any multiple-jump chains)!
        assertTrue("should detect at least 3 valid jump destinations simultaneously", jumps.size() >= 3);

        boolean has2_10 = jumps.stream().anyMatch(j -> j[0] == 2 && j[1] == 10);
        boolean has6_10 = jumps.stream().anyMatch(j -> j[0] == 6 && j[1] == 10);
        boolean has6_14 = jumps.stream().anyMatch(j -> j[0] == 6 && j[1] == 14);

        assertTrue("must contain jump destination (2, 10)", has2_10);
        assertTrue("must contain jump destination (6, 10)", has6_10);
        assertTrue("must contain jump destination (6, 14)", has6_14);
    }

    public void testGetValidHopDestinationsReturnsAllEmptyAdjacentCells() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // At (3, 9), adjacent directions:
        // {-1, -1} -> (2, 8) (alice piece)
        // {-1, 1} -> (2, 10) (alice piece)
        // {0, -2} -> (3, 7) (alice piece)
        // {0, 2} -> (3, 11) (alice piece)
        // {1, -1} -> (4, 8) (empty)
        // {1, 1} -> (4, 10) (empty)
        List<int[]> hops = validator.getValidHopDestinations(3, 9);
        assertEquals("should find 2 empty forward adjacent cells from (3,9)", 2, hops.size());

        boolean has4_8 = hops.stream().anyMatch(h -> h[0] == 4 && h[1] == 8);
        boolean has4_10 = hops.stream().anyMatch(h -> h[0] == 4 && h[1] == 10);
        assertTrue("contains (4, 8)", has4_8);
        assertTrue("contains (4, 10)", has4_10);
    }

    public void testMultipleJumpsChainedAcrossBoard() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        // Place alice piece at (4, 12)
        board.movePiece(0, 12, 4, 12);
        // Place obstacle 1 at (5, 11)
        board.movePiece(13, 9, 5, 11);
        // Landing 1 is (6, 10) -- empty
        // Place obstacle 2 at (7, 9)
        board.movePiece(13, 11, 7, 9);
        // Landing 2 is (8, 8) -- empty

        List<int[]> jumps = validator.getValidJumpDestinations(4, 12);
        boolean hasFirstJump = jumps.stream().anyMatch(j -> j[0] == 6 && j[1] == 10);
        boolean hasChainedJump = jumps.stream().anyMatch(j -> j[0] == 8 && j[1] == 8);

        assertTrue("must contain first single jump landing (6, 10)", hasFirstJump);
        assertTrue("must contain chained multiple jump landing (8, 8)", hasChainedJump);
        assertTrue("multi-jump (4,12) -> (8,8) is valid move", validator.isValidMove("alice", 4, 12, 8, 8));
        assertTrue("isJumpMove recognizes multi-jump", validator.isJumpMove(4, 12, 8, 8));
    }

    public void testFindJumpPathReturnsEachWaypointAlongChain() {
        Board board = new Board(Arrays.asList("alice", "bob"));
        MoveValidator validator = new MoveValidator(board);

        board.movePiece(0, 12, 4, 12);
        board.movePiece(13, 9, 5, 11);
        board.movePiece(13, 11, 7, 9);

        List<int[]> path = validator.findJumpPath(4, 12, 8, 8);
        assertEquals("Multi-jump path must have 3 waypoints (start, mid, end)", 3, path.size());
        assertEquals("Waypoint 0 is start (4, 12)", 4, path.get(0)[0]);
        assertEquals("Waypoint 0 is start (4, 12)", 12, path.get(0)[1]);
        assertEquals("Waypoint 1 is intermediate jump point (6, 10)", 6, path.get(1)[0]);
        assertEquals("Waypoint 1 is intermediate jump point (6, 10)", 10, path.get(1)[1]);
        assertEquals("Waypoint 2 is landing (8, 8)", 8, path.get(2)[0]);
        assertEquals("Waypoint 2 is landing (8, 8)", 8, path.get(2)[1]);
    }
}
