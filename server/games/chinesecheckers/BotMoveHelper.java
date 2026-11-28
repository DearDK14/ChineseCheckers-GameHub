package server.games.chinesecheckers;

import java.util.List;

/**
 * Computes heuristic moves for turn-timeout auto-play on the server.
 */
public final class BotMoveHelper {

    private BotMoveHelper() {}

    public static int[] findBestAutoMove(ChineseCheckersGame game, String player) {
        if (game == null || player == null) {
            return null;
        }
        Board board = game.getBoard();
        MoveValidator validator = game.getMoveValidator();
        if (board == null || validator == null) {
            return null;
        }

        List<String> players = game.getPlayers();
        int pIndex = players.indexOf(player);
        int[] corners = Board.getCornersForPlayerCount(players.size());
        int startCorner = (corners != null && pIndex >= 0 && pIndex < corners.length) ? corners[pIndex] : 0;
        int targetCorner = (startCorner + 3) % 6;
        int[][] targetPositions = Board.getCornerPositions(targetCorner);

        double goalR = 0;
        double goalC = 0;
        for (int[] p : targetPositions) {
            goalR += p[0];
            goalC += p[1];
        }
        goalR /= targetPositions.length;
        goalC /= targetPositions.length;

        int[] bestMove = null;
        double bestDistReduction = -999999.0;

        for (int r = 0; r < Board.getRows(); r++) {
            for (int c = 0; c < Board.getCols(); c++) {
                if (!player.equals(board.getPiece(r, c))) {
                    continue;
                }

                for (int[] hop : validator.getValidHopDestinations(r, c)) {
                    double distBefore = Math.hypot(r - goalR, c - goalC);
                    double distAfter = Math.hypot(hop[0] - goalR, hop[1] - goalC);
                    double reduction = distBefore - distAfter;
                    if (reduction > bestDistReduction || bestMove == null) {
                        bestDistReduction = reduction;
                        bestMove = new int[] {r, c, hop[0], hop[1]};
                    }
                }

                for (int[] jump : validator.getValidJumpDestinations(r, c)) {
                    double distBefore = Math.hypot(r - goalR, c - goalC);
                    double distAfter = Math.hypot(jump[0] - goalR, jump[1] - goalC);
                    double reduction = (distBefore - distAfter) + 0.5;
                    if (reduction > bestDistReduction || bestMove == null) {
                        bestDistReduction = reduction;
                        bestMove = new int[] {r, c, jump[0], jump[1]};
                    }
                }
            }
        }

        return bestMove;
    }
}
