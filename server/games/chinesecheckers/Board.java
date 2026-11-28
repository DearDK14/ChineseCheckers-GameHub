package server.games.chinesecheckers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The classic 121-hole Chinese Checkers "star" board: a central
 * hexagon (61 holes) with six 10-hole triangular points, one at
 * each of the 6 corners (Top, UpperRight, LowerRight, Bottom,
 * LowerLeft, UpperLeft -- clockwise from 12 o'clock).
 *
 * Board cells live on a triangular lattice embedded in a normal
 * (row, col) grid: a cell is only "real" when (row + col) is even,
 * and its 6 neighbors are the offsets {(-1,-1),(-1,1),(0,-2),(0,2),
 * (1,-1),(1,1)} -- see MoveValidator.DIRECTIONS. Geometrically the
 * board is the union of two large overlapping triangles (one
 * pointing up, one pointing down); their intersection is the
 * central hexagon and their non-overlapping parts are the 6 points.
 * This construction was verified by simulation to produce exactly
 * 121 cells with 6 disjoint 10-cell corners.
 */
public class Board {

    private static final int ROWS = 17;
    private static final int COLS = 25;

    private static final int CENTER_COL = 12;

    /** Clockwise from the top: 0=Top, 1=UpperRight, 2=LowerRight, 3=Bottom, 4=LowerLeft, 5=UpperLeft. */
    public static final int CORNER_TOP = 0;
    public static final int CORNER_UPPER_RIGHT = 1;
    public static final int CORNER_LOWER_RIGHT = 2;
    public static final int CORNER_BOTTOM = 3;
    public static final int CORNER_LOWER_LEFT = 4;
    public static final int CORNER_UPPER_LEFT = 5;

    /**
     * Which corners are used for a given player count, and in what
     * order players are assigned to them. 2/3/6-player layouts are
     * the traditional evenly-spaced ones; 4/5-player layouts are a
     * reasonable, commonly used convention (Chinese Checkers has no
     * single official rule for 4- or 5-player games on this board).
     */
    private static final Map<Integer, int[]> CORNERS_BY_PLAYER_COUNT = Map.of(
            2, new int[] {CORNER_TOP, CORNER_BOTTOM},
            3, new int[] {CORNER_TOP, CORNER_LOWER_RIGHT, CORNER_LOWER_LEFT},
            4, new int[] {CORNER_TOP, CORNER_UPPER_RIGHT, CORNER_BOTTOM, CORNER_LOWER_LEFT},
            5, new int[] {CORNER_TOP, CORNER_UPPER_RIGHT, CORNER_LOWER_RIGHT, CORNER_BOTTOM, CORNER_LOWER_LEFT},
            6, new int[] {CORNER_TOP, CORNER_UPPER_RIGHT, CORNER_LOWER_RIGHT, CORNER_BOTTOM, CORNER_LOWER_LEFT, CORNER_UPPER_LEFT}
    );

    private final List<String> players;
    private final Map<String, String> board;
    private final Map<String, Integer> playerCorner;

    public Board(List<String> players) {
        this.players = new java.util.ArrayList<>(players);
        board = new HashMap<>();
        playerCorner = new HashMap<>();

        initializeBoard(this.players);
    }

    private void initializeBoard(List<String> players) {

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (isValidPosition(row, col)) {
                    board.put(getKey(row, col), null);
                }
            }
        }

        initializePieces(players);
    }

    private void initializePieces(List<String> players) {

        int[] corners = CORNERS_BY_PLAYER_COUNT.get(players.size());

        if (corners == null) {
            throw new IllegalArgumentException(
                    "Chinese Checkers supports 2 to 6 players."
            );
        }

        for (int i = 0; i < players.size(); i++) {

            String username = players.get(i);
            int corner = corners[i];

            playerCorner.put(username, corner);

            for (int[] position : getCornerPositions(corner)) {
                board.put(getKey(position[0], position[1]), username);
            }
        }
    }

    public boolean isValidPosition(int row, int col) {

        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return false;
        }

        if ((row + col) % 2 != 0) {
            return false;
        }

        return inUpwardTriangle(row, col) || inDownwardTriangle(row, col);
    }

    // Large triangle with its point at the top (row 0) widening
    // downward -- covers the top point + the hexagon's upper half
    // + the lower-left/lower-right points.
    private boolean inUpwardTriangle(int row, int col) {

        return row >= 0 && row <= 12
                && col >= CENTER_COL - row
                && col <= CENTER_COL + row;
    }

    // Mirror triangle with its point at the bottom (row 16)
    // widening upward -- covers the bottom point + the hexagon's
    // lower half + the upper-left/upper-right points.
    private boolean inDownwardTriangle(int row, int col) {

        int distanceFromBottom = (ROWS - 1) - row;

        return row >= 4 && row <= ROWS - 1
                && col >= CENTER_COL - distanceFromBottom
                && col <= CENTER_COL + distanceFromBottom;
    }

    public String getPiece(int row, int col) {

        if (!isValidPosition(row, col)) {
            return null;
        }

        return board.get(getKey(row, col));
    }

    public boolean isEmpty(int row, int col) {
        return isValidPosition(row, col) && getPiece(row, col) == null;
    }

    public boolean movePiece(int fromRow, int fromCol, int toRow, int toCol) {

        if (!isValidPosition(fromRow, fromCol) || !isValidPosition(toRow, toCol)) {
            return false;
        }

        String piece = getPiece(fromRow, fromCol);

        if (piece == null || !isEmpty(toRow, toCol)) {
            return false;
        }

        board.put(getKey(fromRow, fromCol), null);
        board.put(getKey(toRow, toCol), piece);

        return true;
    }

    public boolean hasPlayerWon(String player) {

        if (player == null) {
            return false;
        }

        int totalPieces = 0;
        int piecesInTarget = 0;

        for (Map.Entry<String, String> entry : board.entrySet()) {

            if (player.equals(entry.getValue())) {

                totalPieces++;

                int[] position = parseKey(entry.getKey());

                if (isInTargetArea(player, position[0], position[1])) {
                    piecesInTarget++;
                }
            }
        }

        return totalPieces > 0 && totalPieces == piecesInTarget;
    }

    private boolean isInTargetArea(String player, int row, int col) {

        // A player's target is the corner *opposite* their own
        // starting corner -- not merely "some" corner, otherwise a
        // player's own untouched home pieces would incorrectly
        // count as "arrived".
        Integer corner = playerCorner.get(player);

        if (corner == null) {
            return false;
        }

        int targetCorner = (corner + 3) % 6;

        for (int[] position : getCornerPositions(targetCorner)) {
            if (position[0] == row && position[1] == col) {
                return true;
            }
        }

        return false;
    }

    public void reset() {
        board.clear();
        playerCorner.clear();
        initializeBoard(players);
    }

    public Map<String, String> getBoardState() {
        return new HashMap<>(board);
    }

    public static int getRows() {
        return ROWS;
    }

    public static int getCols() {
        return COLS;
    }

    private String getKey(int row, int col) {
        return row + "," + col;
    }

    private int[] parseKey(String key) {
        String[] parts = key.split(",");
        return new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }

    /**
     * Returns the 10 board cells for one of the 6 corners. Coordinates
     * were derived from the two-overlapping-triangles construction
     * described in the class Javadoc and verified by simulation to be
     * disjoint, board-valid, and exactly 10 cells per corner.
     */
    public static int[][] getCornerPositions(int corner) {

        switch (corner) {

            case CORNER_TOP:
                return new int[][] {
                        {0, 12},
                        {1, 11}, {1, 13},
                        {2, 10}, {2, 12}, {2, 14},
                        {3, 9}, {3, 11}, {3, 13}, {3, 15}
                };

            case CORNER_BOTTOM:
                return new int[][] {
                        {16, 12},
                        {15, 11}, {15, 13},
                        {14, 10}, {14, 12}, {14, 14},
                        {13, 9}, {13, 11}, {13, 13}, {13, 15}
                };

            case CORNER_LOWER_LEFT:
                return new int[][] {
                        {9, 3},
                        {10, 2}, {10, 4},
                        {11, 1}, {11, 3}, {11, 5},
                        {12, 0}, {12, 2}, {12, 4}, {12, 6}
                };

            case CORNER_LOWER_RIGHT:
                return new int[][] {
                        {9, 21},
                        {10, 20}, {10, 22},
                        {11, 19}, {11, 21}, {11, 23},
                        {12, 18}, {12, 20}, {12, 22}, {12, 24}
                };

            case CORNER_UPPER_LEFT:
                return new int[][] {
                        {7, 3},
                        {6, 2}, {6, 4},
                        {5, 1}, {5, 3}, {5, 5},
                        {4, 0}, {4, 2}, {4, 4}, {4, 6}
                };

            case CORNER_UPPER_RIGHT:
                return new int[][] {
                        {7, 21},
                        {6, 20}, {6, 22},
                        {5, 19}, {5, 21}, {5, 23},
                        {4, 18}, {4, 20}, {4, 22}, {4, 24}
                };

            default:
                throw new IllegalArgumentException("Unknown corner: " + corner);
        }
    }

    public static int[] getCornersForPlayerCount(int playerCount) {
        return CORNERS_BY_PLAYER_COUNT.get(playerCount);
    }
}
