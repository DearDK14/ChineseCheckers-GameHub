package server.games.chinesecheckers;

public class MoveValidator {

    private final Board board;

    private static final int[][] DIRECTIONS = {
            {-1, -1},
            {-1, 1},
            {0, -2},
            {0, 2},
            {1, -1},
            {1, 1}
    };

    public MoveValidator(Board board) {
        this.board = board;
    }

    public boolean isValidMove(
            String player,
            int fromRow,
            int fromCol,
            int toRow,
            int toCol) {

        if (player == null) {
            return false;
        }

        if (!board.isValidPosition(
                fromRow, fromCol)
                || !board.isValidPosition(
                toRow, toCol)) {
            return false;
        }

        String piece =
                board.getPiece(fromRow, fromCol);

        if (!player.equals(piece)) {
            return false;
        }

        if (!board.isEmpty(toRow, toCol)) {
            return false;
        }

        if (isNormalMove(
                fromRow,
                fromCol,
                toRow,
                toCol)) {
            return true;
        }

        return isJumpMove(
                fromRow,
                fromCol,
                toRow,
                toCol
        );
    }

    private boolean isNormalMove(
            int fromRow,
            int fromCol,
            int toRow,
            int toCol) {

        for (int[] direction : DIRECTIONS) {

            int nextRow =
                    fromRow + direction[0];

            int nextCol =
                    fromCol + direction[1];

            if (nextRow == toRow &&
                nextCol == toCol) {
                return true;
            }
        }

        return false;
    }

    public boolean isJumpMove(
            int fromRow,
            int fromCol,
            int toRow,
            int toCol) {

        for (int[] direction : DIRECTIONS) {

            int middleRow =
                    fromRow + direction[0];

            int middleCol =
                    fromCol + direction[1];

            int landingRow =
                    fromRow + direction[0] * 2;

            int landingCol =
                    fromCol + direction[1] * 2;

            if (landingRow == toRow &&
                landingCol == toCol) {

                return board.getPiece(
                        middleRow,
                        middleCol
                ) != null;
            }
        }

        return false;
    }

    /**
     * Checks all 6 directions and returns ALL valid single-jump landing coordinates
     * [landingRow, landingCol] from (row, col).
     *
     * A jump destination is valid if:
     * 1. The intermediate cell (adjacent) is on the board and occupied by any piece.
     * 2. The landing cell (two steps in the same direction) is on the board and empty.
     *
     * @param row Origin row of the piece
     * @param col Origin column of the piece
     * @return List of int[] pairs {landingRow, landingCol} for all valid single-jump destinations
     */
    public java.util.List<int[]> getValidJumpDestinations(int row, int col) {
        java.util.List<int[]> destinations = new java.util.ArrayList<>();

        if (!board.isValidPosition(row, col)) {
            return destinations;
        }

        for (int[] direction : DIRECTIONS) {
            int middleRow = row + direction[0];
            int middleCol = col + direction[1];
            int landingRow = row + direction[0] * 2;
            int landingCol = col + direction[1] * 2;

            if (board.isValidPosition(middleRow, middleCol)
                    && board.isValidPosition(landingRow, landingCol)
                    && board.getPiece(middleRow, middleCol) != null
                    && board.isEmpty(landingRow, landingCol)) {
                destinations.add(new int[]{landingRow, landingCol});
            }
        }

        return destinations;
    }

    /**
     * Checks all 6 directions and returns ALL valid normal hop (1-step adjacent)
     * coordinates [toRow, toCol] from (row, col).
     *
     * @param row Origin row of the piece
     * @param col Origin column of the piece
     * @return List of int[] pairs {toRow, toCol} for all valid normal hop destinations
     */
    public java.util.List<int[]> getValidHopDestinations(int row, int col) {
        java.util.List<int[]> destinations = new java.util.ArrayList<>();

        if (!board.isValidPosition(row, col)) {
            return destinations;
        }

        for (int[] direction : DIRECTIONS) {
            int nextRow = row + direction[0];
            int nextCol = col + direction[1];

            if (board.isValidPosition(nextRow, nextCol) && board.isEmpty(nextRow, nextCol)) {
                destinations.add(new int[]{nextRow, nextCol});
            }
        }

        return destinations;
    }

    public boolean isJumpPossible(
            int row,
            int col) {

        return !getValidJumpDestinations(row, col).isEmpty();
    }
}