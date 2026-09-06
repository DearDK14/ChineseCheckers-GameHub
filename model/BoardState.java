package model;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client-side mirror of server.games.chinesecheckers.Board.
 *
 * The server sends the board as the raw output of
 * Map.toString(), e.g. "{0,8=alice, 1,7=null, ...}". This class
 * parses that string back into row/col -> occupant lookups so the
 * GUI doesn't need to duplicate any server logic.
 */
public class BoardState {

    // Must mirror server.games.chinesecheckers.Board's dimensions
    // and validity rule (true 6-pointed star board).
    private static final int ROWS = 17;
    private static final int COLS = 25;
    private static final int CENTER_COL = 12;

    // Matches "row,col=value" pairs regardless of the ", " glue
    // between entries -- usernames/board keys never contain
    // "=" or whitespace, so this is safe to scan left-to-right.
    private static final Pattern ENTRY_PATTERN =
            Pattern.compile("(\\d+),(\\d+)=(null|[^,}]+?)(?=,\\s*\\d+,\\d+=|\\})");

    private final Map<String, String> occupants = new HashMap<>();

    public static BoardState parse(String raw) {

        BoardState state = new BoardState();

        if (raw == null || raw.isBlank()) {
            return state;
        }

        Matcher matcher = ENTRY_PATTERN.matcher(raw);

        while (matcher.find()) {

            String row = matcher.group(1);
            String col = matcher.group(2);
            String value = matcher.group(3);

            if (!"null".equals(value)) {
                state.occupants.put(row + "," + col, value);
            }
        }

        return state;
    }

    public String getOccupant(int row, int col) {
        return occupants.get(row + "," + col);
    }

    public boolean isOccupied(int row, int col) {
        return occupants.containsKey(row + "," + col);
    }

    /** Same cell-validity rule as the server's Board.isValidPosition. */
    public static boolean isValidPosition(int row, int col) {

        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return false;
        }

        if ((row + col) % 2 != 0) {
            return false;
        }

        boolean inUpwardTriangle = row <= 12
                && col >= CENTER_COL - row
                && col <= CENTER_COL + row;

        boolean inDownwardTriangle = row >= 4
                && col >= CENTER_COL - (ROWS - 1 - row)
                && col <= CENTER_COL + (ROWS - 1 - row);

        return inUpwardTriangle || inDownwardTriangle;
    }

    public static int rows() {
        return ROWS;
    }

    public static int cols() {
        return COLS;
    }
}
