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

                if (board.getPiece(
                        middleRow,
                        middleCol
                ) != null) {
                    return true;
                }
            }
        }

        for (int[] dest : getValidJumpDestinations(fromRow, fromCol)) {
            if (dest[0] == toRow && dest[1] == toCol) {
                return true;
            }
        }

        return false;
    }

    /**
     * Checks all 6 directions and returns ALL valid jump landing coordinates
     * [landingRow, landingCol] from (row, col), including single jumps and
     * reachable multiple jumps (chain jumps) across all sides of the marble.
     *
     * A jump destination is valid if:
     * 1. The intermediate cell (adjacent) is on the board and occupied by any piece.
     * 2. The landing cell (two steps in the same direction) is on the board and empty.
     * 3. Multiple jumps can chain through consecutive jumps over pieces across any of the 6 directions.
     *
     * @param row Origin row of the piece
     * @param col Origin column of the piece
     * @return List of int[] pairs {landingRow, landingCol} for all reachable jump destinations
     */
    public java.util.List<int[]> getValidJumpDestinations(int row, int col) {
        java.util.List<int[]> destinations = new java.util.ArrayList<>();

        if (!board.isValidPosition(row, col)) {
            return destinations;
        }

        java.util.Queue<int[]> queue = new java.util.LinkedList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();

        queue.add(new int[]{row, col});
        visited.add(row + "," + col);

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int currRow = curr[0];
            int currCol = curr[1];

            for (int[] direction : DIRECTIONS) {
                int middleRow = currRow + direction[0];
                int middleCol = currCol + direction[1];
                int landingRow = currRow + direction[0] * 2;
                int landingCol = currCol + direction[1] * 2;

                if (!board.isValidPosition(middleRow, middleCol)) {
                    continue;
                }
                // Origin (row, col) has no piece to jump over because the piece moved away
                if (middleRow == row && middleCol == col) {
                    continue;
                }
                if (board.getPiece(middleRow, middleCol) == null) {
                    continue;
                }

                if (!board.isValidPosition(landingRow, landingCol)) {
                    continue;
                }
                // Cannot land back on the origin
                if (landingRow == row && landingCol == col) {
                    continue;
                }
                if (!board.isEmpty(landingRow, landingCol)) {
                    continue;
                }

                String key = landingRow + "," + landingCol;
                if (!visited.contains(key)) {
                    visited.add(key);
                    destinations.add(new int[]{landingRow, landingCol});
                    queue.add(new int[]{landingRow, landingCol});
                }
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

    /**
     * Finds the sequence of jump coordinates [P0, P1, P2, ... Pk] taken from
     * (fromRow, fromCol) to (toRow, toCol) across intermediate jump landing points.
     *
     * @param fromRow Origin row
     * @param fromCol Origin col
     * @param toRow Destination row
     * @param toCol Destination col
     * @return List of int[] coordinates for each waypoint in the jump path
     */
    public java.util.List<int[]> findJumpPath(int fromRow, int fromCol, int toRow, int toCol) {
        if (fromRow == toRow && fromCol == toCol) {
            return java.util.Collections.singletonList(new int[]{fromRow, fromCol});
        }

        // Direct adjacent hop
        for (int[] d : DIRECTIONS) {
            if (fromRow + d[0] == toRow && fromCol + d[1] == toCol) {
                return java.util.Arrays.asList(new int[]{fromRow, fromCol}, new int[]{toRow, toCol});
            }
        }

        java.util.Queue<java.util.List<int[]>> queue = new java.util.LinkedList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();

        queue.add(java.util.Collections.singletonList(new int[]{fromRow, fromCol}));
        visited.add(fromRow + "," + fromCol);

        while (!queue.isEmpty()) {
            java.util.List<int[]> path = queue.poll();
            int[] curr = path.get(path.size() - 1);

            for (int[] direction : DIRECTIONS) {
                int middleRow = curr[0] + direction[0];
                int middleCol = curr[1] + direction[1];
                int landingRow = curr[0] + direction[0] * 2;
                int landingCol = curr[1] + direction[1] * 2;

                if (!board.isValidPosition(middleRow, middleCol)) {
                    continue;
                }
                if (middleRow == fromRow && middleCol == fromCol) {
                    continue;
                }
                if (board.getPiece(middleRow, middleCol) == null) {
                    continue;
                }

                if (!board.isValidPosition(landingRow, landingCol)) {
                    continue;
                }
                if (landingRow == fromRow && landingCol == fromCol) {
                    continue;
                }
                // Landing must be empty or is the destination itself
                if (!board.isEmpty(landingRow, landingCol) && !(landingRow == toRow && landingCol == toCol)) {
                    continue;
                }

                String key = landingRow + "," + landingCol;
                if (!visited.contains(key)) {
                    visited.add(key);
                    java.util.List<int[]> nextPath = new java.util.ArrayList<>(path);
                    nextPath.add(new int[]{landingRow, landingCol});

                    if (landingRow == toRow && landingCol == toCol) {
                        return nextPath;
                    }
                    queue.add(nextPath);
                }
            }
        }

        return java.util.Arrays.asList(new int[]{fromRow, fromCol}, new int[]{toRow, toCol});
    }
}