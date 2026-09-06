package server.games.chinesecheckers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChineseCheckersGame {

    public enum GameStatus {
        WAITING,
        PLAYING,
        FINISHED
    }

    private final List<String> players;
    private final Board board;
    private final MoveValidator moveValidator;

    private GameStatus status;
    private int currentPlayerIndex;
    private String winner;

    public ChineseCheckersGame(List<String> players) {

        if (players == null ||
            players.size() < 2 ||
            players.size() > 6) {
            throw new IllegalArgumentException(
                    "Chinese Checkers requires 2 to 6 players."
            );
        }

        this.players = new ArrayList<>(players);
        this.board = new Board(this.players);
        this.moveValidator = new MoveValidator(board);

        this.status = GameStatus.WAITING;
        this.currentPlayerIndex = 0;
        this.winner = null;
    }

    public synchronized boolean startGame() {

        if (status != GameStatus.WAITING) {
            return false;
        }

        status = GameStatus.PLAYING;
        currentPlayerIndex = 0;

        return true;
    }

    public synchronized boolean makeMove(
            String player,
            int fromRow,
            int fromCol,
            int toRow,
            int toCol) {

        if (status != GameStatus.PLAYING) {
            return false;
        }

        if (player == null ||
            !player.equals(getCurrentPlayer())) {
            return false;
        }

        if (!board.isValidPosition(fromRow, fromCol) ||
            !board.isValidPosition(toRow, toCol)) {
            return false;
        }

        if (!moveValidator.isValidMove(
                player,
                fromRow,
                fromCol,
                toRow,
                toCol)) {
            return false;
        }

        board.movePiece(
                fromRow,
                fromCol,
                toRow,
                toCol
        );

        if (board.hasPlayerWon(player)) {
            winner = player;
            status = GameStatus.FINISHED;
            return true;
        }

        // Single move per turn: every valid move (normal hop or jump) completes the turn immediately!
        nextPlayer();
        return true;
    }

    /**
     * Handles a player leaving or forfeiting an active game.
     * The leaving player loses; remaining active player wins.
     */
    public synchronized boolean forfeit(String leavingPlayer) {
        if (status != GameStatus.PLAYING) {
            return false;
        }

        if (leavingPlayer == null || !players.contains(leavingPlayer)) {
            return false;
        }

        String remainingWinner = null;
        for (String p : players) {
            if (!p.equals(leavingPlayer)) {
                remainingWinner = p;
                break;
            }
        }

        this.winner = remainingWinner;
        this.status = GameStatus.FINISHED;
        return true;
    }

    /** Voluntarily ending turn is disabled because chaining is disabled. */
    public synchronized boolean endTurn(String player) {
        return false;
    }

    /** Always false: jump chains are completely disabled. */
    public synchronized boolean isChainOpen() {
        return false;
    }

    /**
     * Skips or times out the current player's turn, advancing to the next player.
     * @return the name of the new current player
     */
    public synchronized String skipTurn() {
        if (status != GameStatus.PLAYING) {
            return getCurrentPlayer();
        }
        nextPlayer();
        return getCurrentPlayer();
    }

    private void nextPlayer() {

        currentPlayerIndex =
                (currentPlayerIndex + 1)
                        % players.size();
    }

    public synchronized String getCurrentPlayer() {

        if (players.isEmpty()) {
            return null;
        }

        return players.get(currentPlayerIndex);
    }

    public synchronized List<String> getPlayers() {

        return Collections.unmodifiableList(
                new ArrayList<>(players)
        );
    }

    public synchronized GameStatus getStatus() {

        return status;
    }

    public synchronized String getWinner() {

        return winner;
    }

    public Board getBoard() {

        return board;
    }

    public MoveValidator getMoveValidator() {

        return moveValidator;
    }

    public int getPlayerCount() {

        return players.size();
    }

    public boolean isFinished() {

        return status == GameStatus.FINISHED;
    }

    public synchronized void resetGame() {

        board.reset();

        status = GameStatus.WAITING;
        currentPlayerIndex = 0;
        winner = null;
    }
}