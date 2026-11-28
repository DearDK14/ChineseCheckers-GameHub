package client;

import model.BoardState;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Modern Deluxe BoardPanel for Chinese Checkers.
 * Features:
 * - Premium dark aesthetic board with realistic depth and lighting
 * - 3D glossy marble pieces with specular highlights and subsurface bounce reflections
 * - Distinct hop (emerald) vs jump (amber-gold) legal move indicators
 * - Pulsating golden selection halo
 * - Smooth piece movement animation (180ms)
 * - Complete adherence to Chinese Checkers board geometry & coordinates
 */
public class BoardPanel extends JPanel {

    public interface MoveRequestListener {
        void onMoveRequested(int fromRow, int fromCol, int toRow, int toCol);
    }

    private static final int ROWS = BoardState.rows();
    private static final int COLS = BoardState.cols();

    // Six standard player colors matching modern aesthetic
    public static final Color[] PALETTE = {
            new Color(0xEF4444), // Player 1: Red
            new Color(0x3B82F6), // Player 2: Blue
            new Color(0x10B981), // Player 3: Green
            new Color(0xF59E0B), // Player 4: Yellow
            new Color(0xA855F7), // Player 5: Purple
            new Color(0xF97316)  // Player 6: Orange
    };

    // Natural Water UI Theme Colors (matching ChineseCheckersClient)
    public static final Color CANDY_RED    = new Color(0xDC, 0x26, 0x26);
    public static final Color CANDY_ORANGE = new Color(0xEA, 0x58, 0x0C);
    public static final Color CANDY_YELLOW = new Color(0xF5, 0x9E, 0x0B);
    public static final Color CANDY_GREEN  = new Color(0x05, 0x96, 0x69);
    public static final Color CANDY_CYAN   = new Color(0x06, 0xB6, 0xD4);
    public static final Color CANDY_PURPLE = new Color(0x02, 0x84, 0xC7);
    public static final Color CANDY_PINK   = new Color(0x0D, 0x94, 0x88);

    // Compatibility aliases
    public static final Color RAINBOW_RED    = CANDY_RED;
    public static final Color RAINBOW_ORANGE = CANDY_ORANGE;
    public static final Color RAINBOW_YELLOW = CANDY_YELLOW;
    public static final Color RAINBOW_GREEN  = CANDY_GREEN;
    public static final Color RAINBOW_BLUE   = CANDY_CYAN;
    public static final Color RAINBOW_INDIGO = CANDY_PURPLE;
    public static final Color RAINBOW_VIOLET = CANDY_PINK;

    // Board theme colors - Crystal Ice-Aqua Star Board over Natural Water
    private static final Color PANEL_BG = new Color(0xCE, 0xF2, 0xFE);
    private static final Color PANEL_BG_BOTTOM = new Color(0x78, 0xCF, 0xF4);
    private static final Color BOARD_GRADIENT_TOP = new Color(0xF4, 0xFB, 0xFF);
    private static final Color BOARD_GRADIENT_BOTTOM = new Color(0xD8, 0xF1, 0xFD);
    private static final Color BOARD_OUTER_RIM = new Color(0x02, 0x84, 0xC7);
    private static final Color BOARD_INNER_BORDER = new Color(0x06, 0xB6, 0xD4);

    private static final Color HOLE_WELL = new Color(0xE1, 0xF0, 0xFA);
    private static final Color HOLE_RIM = new Color(0xB8, 0xDC, 0xEE);
    private static final Color HOLE_SHADOW = new Color(0x0A, 0x25, 0x40, 28);

    // Move highlights
    private static final Color SELECT_GLOW = CANDY_YELLOW;   // Selected piece
    private static final Color HOP_COLOR = CANDY_CYAN;       // Valid normal hop
    private static final Color JUMP_COLOR = CANDY_PURPLE;    // Possible jump (◎)
    private static final Color LAST_MOVE_COLOR = CANDY_GREEN;// Successful move
    private static final Color WARNING_COLOR = CANDY_ORANGE; // Warning
    private static final Color INVALID_COLOR = CANDY_RED;    // Invalid action

    private static final int[][] DIRECTIONS = {
            {-1, -1}, {-1, 1},
            {0, -2},  {0, 2},
            {1, -1},  {1, 1}
    };

    private BoardState state = BoardState.parse(null);
    private final Map<String, Color> playerColors = new LinkedHashMap<>();
    private final Map<Integer, Color> cornerColors = new LinkedHashMap<>();
    private final List<String> lastPlayersList = new ArrayList<>();
    private Integer myTargetCorner = null;
    private String currentPlayer;
    private String myUsername;

    public interface BoardSoundListener {
        void onMarbleSelected();
        void onInvalidClick();
    }

    private Integer selectedRow;
    private Integer selectedCol;
    private MoveRequestListener moveListener;
    private BoardSoundListener soundListener;
    private boolean interactive = true;

    // Movement highlights: hops vs jumps
    private final List<Point> validHops = new ArrayList<>();
    private final List<Point> validJumps = new ArrayList<>();
    private final Map<Point, List<Point>> jumpPaths = new HashMap<>();
    private Point lastMoveFrom = null;
    private Point lastMoveTo = null;
    private List<Point> lastMovePath = new ArrayList<>();
    private List<Point> pendingMovePath = null;

    // Pulse animation
    private double pulsePhase = 0;
    private final Timer pulseTimer;

    // Smooth piece movement animation
    private boolean isAnimating = false;
    private List<Point> animPath = null;
    private Point animStartPix = null;
    private Point animEndPix = null;
    private Color animPieceColor = null;
    private boolean animPieceMine = false;
    private double animProgress = 1.0;
    private Timer animTimer = null;
    private Point animHideCell = null; // Cell hidden during animation

    public BoardPanel() {
        setBackground(PANEL_BG);
        setPreferredSize(new Dimension(720, 560));
        setOpaque(false);

        pulseTimer = new Timer(35, e -> {
            if (selectedRow != null) {
                pulsePhase = (pulsePhase + 0.16) % (Math.PI * 2);
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        });
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) {
            this.selectedRow = null;
            this.selectedCol = null;
            this.validHops.clear();
            this.validJumps.clear();
            if (pulseTimer != null) pulseTimer.stop();
        }
        repaint();
    }

    public boolean isInteractive() {
        return interactive;
    }

    public void setMoveListener(MoveRequestListener listener) {
        this.moveListener = listener;
    }

    public void setSoundListener(BoardSoundListener listener) {
        this.soundListener = listener;
    }

    public void setPlayers(List<String> players) {
        playerColors.clear();
        lastPlayersList.clear();
        if (players != null) {
            lastPlayersList.addAll(players);
            for (int i = 0; i < players.size() && i < PALETTE.length; i++) {
                playerColors.put(players.get(i), PALETTE[i]);
            }
        }
        rebuildCornerMappings();
        repaint();
    }

    private void rebuildCornerMappings() {
        cornerColors.clear();
        myTargetCorner = null;
        if (lastPlayersList.isEmpty()) return;

        int[] corners = server.games.chinesecheckers.Board.getCornersForPlayerCount(lastPlayersList.size());
        if (corners == null) corners = new int[]{0, 3};

        for (int i = 0; i < lastPlayersList.size() && i < corners.length; i++) {
            int corner = corners[i];
            Color c = PALETTE[i % PALETTE.length];
            cornerColors.put(corner, c);
            if (myUsername != null && myUsername.equals(lastPlayersList.get(i))) {
                myTargetCorner = (corner + 3) % 6;
            }
        }
    }

    public Color getPlayerColor(String player) {
        return playerColors.getOrDefault(player, PALETTE[0]);
    }

    public void setMyUsername(String username) {
        this.myUsername = username;
        rebuildCornerMappings();
        repaint();
    }

    public BoardState getState() {
        return state;
    }

    public void selectCell(int row, int col) {
        this.selectedRow = row;
        this.selectedCol = col;
        recalculateValidDestinations();
        if (pulseTimer != null && !pulseTimer.isRunning()) {
            pulseTimer.start();
        }
        repaint();
    }

    public void updateState(BoardState state, String currentPlayer) {
        stopAnimation();
        this.state = state;
        this.currentPlayer = currentPlayer;
        this.selectedRow = null;
        this.selectedCol = null;
        this.validHops.clear();
        this.validJumps.clear();
        if (pulseTimer != null) pulseTimer.stop();
        repaint();
    }

    public int getValidJumpCount() {
        return validJumps.size();
    }

    public int getValidHopCount() {
        return validHops.size();
    }

    public void setLastMove(int fromRow, int fromCol, int toRow, int toCol) {
        this.lastMoveFrom = new Point(fromRow, fromCol);
        this.lastMoveTo = new Point(toRow, toCol);

        if (pendingMovePath != null && !pendingMovePath.isEmpty()
                && pendingMovePath.get(0).x == fromRow && pendingMovePath.get(0).y == fromCol
                && pendingMovePath.get(pendingMovePath.size() - 1).x == toRow
                && pendingMovePath.get(pendingMovePath.size() - 1).y == toCol) {
            this.lastMovePath = new ArrayList<>(pendingMovePath);
            this.pendingMovePath = null;
        } else {
            this.lastMovePath = findMovePath(fromRow, fromCol, toRow, toCol);
        }
        repaint();
    }

    public void setLastMovePath(List<Point> path) {
        if (path != null && !path.isEmpty()) {
            this.lastMoveFrom = path.get(0);
            this.lastMoveTo = path.get(path.size() - 1);
            this.lastMovePath = new ArrayList<>(path);
        } else {
            clearLastMove();
        }
        repaint();
    }

    public List<Point> getLastMovePath() {
        return lastMovePath != null ? new ArrayList<>(lastMovePath) : new ArrayList<>();
    }

    public void clearLastMove() {
        this.lastMoveFrom = null;
        this.lastMoveTo = null;
        this.lastMovePath.clear();
        this.pendingMovePath = null;
        repaint();
    }

    /**
     * Finds the sequence of jump coordinates [P0, P1, P2, ... Pk] taken from
     * (fromRow, fromCol) to (toRow, toCol) across intermediate jump landing points.
     */
    public List<Point> findMovePath(int fromRow, int fromCol, int toRow, int toCol) {
        Point from = new Point(fromRow, fromCol);
        Point to = new Point(toRow, toCol);
        if (from.equals(to)) {
            return Collections.singletonList(from);
        }

        // Direct adjacent hop
        for (int[] d : DIRECTIONS) {
            if (fromRow + d[0] == toRow && fromCol + d[1] == toCol) {
                return Arrays.asList(from, to);
            }
        }

        // If jumpPaths already has the path, use it!
        for (Map.Entry<Point, List<Point>> entry : jumpPaths.entrySet()) {
            if (entry.getKey().x == toRow && entry.getKey().y == toCol) {
                List<Point> p = entry.getValue();
                if (p != null && !p.isEmpty() && p.get(0).x == fromRow && p.get(0).y == fromCol) {
                    return new ArrayList<>(p);
                }
            }
        }

        // BFS to find the jump sequence from (fromRow, fromCol) to (toRow, toCol)
        Queue<List<Point>> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        queue.add(Collections.singletonList(from));
        visited.add(fromRow + "," + fromCol);

        while (!queue.isEmpty()) {
            List<Point> path = queue.poll();
            Point curr = path.get(path.size() - 1);

            for (int[] d : DIRECTIONS) {
                int midR = curr.x + d[0];
                int midC = curr.y + d[1];
                int landR = curr.x + d[0] * 2;
                int landC = curr.y + d[1] * 2;

                if (!BoardState.isValidPosition(midR, midC)) continue;
                // Origin (fromRow, fromCol) has no piece to jump over
                if (midR == fromRow && midC == fromCol) continue;
                if (state != null && !state.isOccupied(midR, midC)) continue;

                if (!BoardState.isValidPosition(landR, landC)) continue;
                if (landR == fromRow && landC == fromCol) continue;
                // Landing must be empty OR is the destination (toRow, toCol)
                if (state != null && state.isOccupied(landR, landC) && !(landR == toRow && landC == toCol)) continue;

                String key = landR + "," + landC;
                if (!visited.contains(key)) {
                    visited.add(key);
                    Point landPt = new Point(landR, landC);
                    List<Point> nextPath = new ArrayList<>(path);
                    nextPath.add(landPt);

                    if (landPt.equals(to)) {
                        return nextPath;
                    }
                    queue.add(nextPath);
                }
            }
        }

        return Arrays.asList(from, to);
    }

    /**
     * Triggers a smooth movement animation for a piece from (fromRow, fromCol) to (toRow, toCol)
     * traversing each waypoint in a multi-jump chain.
     */
    public void startPieceAnimation(int fromRow, int fromCol, int toRow, int toCol, String occupant, Runnable onComplete) {
        stopAnimation();

        if (lastMovePath != null && !lastMovePath.isEmpty()
                && lastMovePath.get(0).x == fromRow && lastMovePath.get(0).y == fromCol
                && lastMovePath.get(lastMovePath.size() - 1).x == toRow
                && lastMovePath.get(lastMovePath.size() - 1).y == toCol) {
            this.animPath = new ArrayList<>(lastMovePath);
        } else {
            this.animPath = findMovePath(fromRow, fromCol, toRow, toCol);
        }
        if (this.animPath == null || this.animPath.size() < 2) {
            this.animPath = Arrays.asList(new Point(fromRow, fromCol), new Point(toRow, toCol));
        }

        animStartPix = toPixel(fromRow, fromCol);
        animEndPix = toPixel(toRow, toCol);
        animPieceColor = playerColors.getOrDefault(occupant, PALETTE[0]);
        animPieceMine = occupant != null && occupant.equals(myUsername);
        animHideCell = new Point(toRow, toCol);
        animProgress = 0.0;
        isAnimating = true;

        int numSegments = Math.max(1, this.animPath.size() - 1);
        final int framesPerSegment = 5;
        final int totalFrames = framesPerSegment * numSegments;
        final int intervalMs = 12;

        animTimer = new Timer(intervalMs, e -> {
            animProgress += (1.0 / totalFrames);
            if (animProgress >= 1.0) {
                stopAnimation();
                if (onComplete != null) {
                    onComplete.run();
                }
            }
            repaint();
        });
        animTimer.start();
    }

    private void stopAnimation() {
        if (animTimer != null) {
            animTimer.stop();
            animTimer = null;
        }
        isAnimating = false;
        animProgress = 1.0;
        animHideCell = null;
        animPath = null;
    }

    private double cellSize() {
        int usableW = getWidth() - 70;
        int usableH = getHeight() - 70;

        double csFromWidth = usableW / 13.8;
        double csFromHeight = usableH / ((ROWS - 1 + 1.8) * 0.866);

        return Math.max(Math.min(csFromWidth, csFromHeight), 4);
    }

    public Point toPixel(int row, int col) {
        double cs = cellSize();
        double originX = getWidth() / 2.0;
        double boardHeight = (ROWS - 1) * cs * 0.866;
        double originY = (getHeight() - boardHeight) / 2.0;

        double x = originX + (col - 12) * (cs / 2.0);
        double y = originY + row * cs * 0.866;

        return new Point((int) Math.round(x), (int) Math.round(y));
    }

    private static final int[][] HEX_TIPS = {
            {0, 12}, {4, 24}, {12, 24},
            {16, 12}, {12, 0}, {4, 0}
    };

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        drawBackground(g2);
        drawBoardCard(g2);

        double cs = cellSize();
        double r = Math.max(cs * 0.38, 5);

        // 0. Subtle home corner tints & target goal indicator
        drawCornerTints(g2, r);

        // 1. Draw all board holes
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (!BoardState.isValidPosition(row, col)) continue;

                Point p = toPixel(row, col);
                drawHole(g2, p, r);
            }
        }

        // 2. Draw valid destination highlights (hops & jumps)
        if (!validHops.isEmpty() || !validJumps.isEmpty()) {
            drawValidDestinations(g2, r);
        }

        // 4. Draw selected-cell pulsing golden halo
        if (selectedRow != null && selectedCol != null) {
            Point p = toPixel(selectedRow, selectedCol);
            drawSelectedCell(g2, p, r);
        }

        // 5. Draw static pieces
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (!BoardState.isValidPosition(row, col)) continue;

                // If currently animating into this cell, hide static piece until animation lands
                if (animHideCell != null && animHideCell.x == row && animHideCell.y == col) {
                    continue;
                }

                String occupant = state.getOccupant(row, col);
                if (occupant == null) continue;

                Point p = toPixel(row, col);
                Color pieceColor = playerColors.getOrDefault(occupant, PALETTE[0]);
                boolean isMine = occupant.equals(myUsername);

                drawPiece(g2, p, r, pieceColor, isMine, false);
            }
        }

        // 6. Draw piece in-flight during smooth animation along waypoints
        if (isAnimating && animPath != null && animPath.size() >= 2 && animProgress < 1.0) {
            int numSegments = animPath.size() - 1;
            double scaledT = Math.min(numSegments - 0.0001, animProgress * numSegments);
            int segIdx = (int) Math.floor(scaledT);
            double segT = scaledT - segIdx;
            double ease = easeOutCubic(segT);

            Point pA = toPixel(animPath.get(segIdx).x, animPath.get(segIdx).y);
            Point pB = toPixel(animPath.get(segIdx + 1).x, animPath.get(segIdx + 1).y);

            double currX = pA.x + (pB.x - pA.x) * ease;
            double currY = pA.y + (pB.y - pA.y) * ease;

            // Parabolic jump arc effect: slight upward lift during each jump
            double arcLift = Math.sin(segT * Math.PI) * (r * 0.45);
            Point currP = new Point((int) Math.round(currX), (int) Math.round(currY - arcLift));

            drawPiece(g2, currP, r * 1.08, animPieceColor, animPieceMine, true);
        } else if (isAnimating && animStartPix != null && animEndPix != null && animProgress < 1.0) {
            double ease = easeOutCubic(animProgress);
            double currX = animStartPix.x + (animEndPix.x - animStartPix.x) * ease;
            double currY = animStartPix.y + (animEndPix.y - animStartPix.y) * ease;
            Point currP = new Point((int) Math.round(currX), (int) Math.round(currY));
            drawPiece(g2, currP, r * 1.06, animPieceColor, animPieceMine, true);
        }

        drawBoardCaption(g2);
        g2.dispose();
    }

    private double easeOutCubic(double t) {
        return 1.0 - Math.pow(1.0 - t, 3);
    }

    private void drawBackground(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        if (isOpaque()) {
            GradientPaint bgGrad = new GradientPaint(
                    0, 0, PANEL_BG,
                    0, h, PANEL_BG_BOTTOM
            );
            g2.setPaint(bgGrad);
            g2.fillRect(0, 0, w, h);
        }

        // Soft oceanic sunlit halo centered behind the floating star board
        float radius = (float) Math.max(200, Math.min(w, h) * 0.52);
        RadialGradientPaint halo = new RadialGradientPaint(
                new Point2D.Double(w / 2.0, h / 2.0),
                radius,
                new float[]{0f, 0.55f, 1f},
                new Color[]{
                        new Color(0xEC, 0xFE, 0xFF, 85),
                        new Color(0x7D, 0xD3, 0xFC, 35),
                        new Color(0x7D, 0xD3, 0xFC, 0)
                }
        );
        g2.setPaint(halo);
        g2.fillOval((int) (w / 2.0 - radius), (int) (h / 2.0 - radius), (int) (radius * 2), (int) (radius * 2));
    }

    private void drawCornerTints(Graphics2D g2, double r) {
        if (cornerColors.isEmpty() && myTargetCorner == null) return;

        Stroke oldStroke = g2.getStroke();
        for (int corner = 0; corner < 6; corner++) {
            Color tintCol = cornerColors.get(corner);
            boolean isMyTarget = (myTargetCorner != null && myTargetCorner == corner);
            if (tintCol == null && !isMyTarget) continue;

            int[][] cells = server.games.chinesecheckers.Board.getCornerPositions(corner);
            if (cells == null || cells.length < 10) continue;

            Point v0 = toPixel(cells[0][0], cells[0][1]);
            Point v1 = toPixel(cells[6][0], cells[6][1]);
            Point v2 = toPixel(cells[9][0], cells[9][1]);
            double cx = (v0.x + v1.x + v2.x) / 3.0;
            double cy = (v0.y + v1.y + v2.y) / 3.0;
            Polygon tri = scaledPolygon(new Point[]{v0, v1, v2}, cx, cy, r * 1.18);

            if (tintCol != null) {
                g2.setColor(new Color(tintCol.getRed(), tintCol.getGreen(), tintCol.getBlue(), 24));
                g2.fillPolygon(tri);

                g2.setColor(new Color(tintCol.getRed(), tintCol.getGreen(), tintCol.getBlue(), 75));
                g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolygon(tri);
            }

            if (isMyTarget) {
                float[] dash = {5f, 4f};
                g2.setColor(new Color(0x02, 0x84, 0xC7, 175));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
                g2.drawPolygon(tri);
            }
        }
        g2.setStroke(oldStroke);
    }

    private void drawBoardCard(Graphics2D g2) {
        double cs = cellSize();
        double padding = cs * 1.10;

        Point[] tips = new Point[HEX_TIPS.length];
        double sumX = 0;
        double sumY = 0;

        for (int i = 0; i < HEX_TIPS.length; i++) {
            tips[i] = toPixel(HEX_TIPS[i][0], HEX_TIPS[i][1]);
            sumX += tips[i].x;
            sumY += tips[i].y;
        }

        double cx = sumX / tips.length;
        double cy = sumY / tips.length;

        Polygon outer = scaledPolygon(tips, cx, cy, padding);

        // Multi-layered soft drop shadows to lift candy board off table
        for (int i = 12; i >= 2; i -= 2) {
            g2.setColor(new Color(0x0F, 0x17, 0x2A, 14));
            Polygon shadow = scaledPolygon(tips, cx, cy, padding + i);
            g2.fillPolygon(shadow);
        }

        // Crisp colorful board surface gradient
        GradientPaint boardGrad = new GradientPaint(
                0, (float) (cy - padding * 2.2), BOARD_GRADIENT_TOP,
                0, (float) (cy + padding * 2.2), BOARD_GRADIENT_BOTTOM
        );
        g2.setPaint(boardGrad);
        g2.fillPolygon(outer);

        // Subtle inner rim highlight
        g2.setColor(new Color(255, 255, 255, 220));
        g2.setStroke(new BasicStroke(4f));
        g2.drawPolygon(outer);

        // Inner border (Cyan accent)
        g2.setColor(BOARD_INNER_BORDER);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawPolygon(outer);

        // Vibrant Purple outer rim accent
        g2.setColor(new Color(BOARD_OUTER_RIM.getRed(), BOARD_OUTER_RIM.getGreen(), BOARD_OUTER_RIM.getBlue(), 160));
        g2.setStroke(new BasicStroke(2.6f));
        g2.drawPolygon(outer);
    }

    private Polygon scaledPolygon(Point[] tips, double cx, double cy, double padding) {
        Polygon polygon = new Polygon();
        for (Point tip : tips) {
            double dx = tip.x - cx;
            double dy = tip.y - cy;
            double dist = Math.max(Math.sqrt(dx * dx + dy * dy), 1);
            double scale = (dist + padding) / dist;
            polygon.addPoint((int) Math.round(cx + dx * scale), (int) Math.round(cy + dy * scale));
        }
        return polygon;
    }

    private void drawHole(Graphics2D g2, Point p, double r) {
        double outerR = r * 0.90;
        double innerR = r * 0.68;

        // Soft drop shadow below hole
        g2.setColor(HOLE_SHADOW);
        g2.fillOval((int) Math.round(p.x - outerR), (int) Math.round(p.y - outerR + 1.5),
                (int) Math.round(2 * outerR), (int) Math.round(2 * outerR));

        // Outer beveled ring
        g2.setColor(HOLE_RIM);
        g2.fillOval((int) Math.round(p.x - outerR), (int) Math.round(p.y - outerR),
                (int) Math.round(2 * outerR), (int) Math.round(2 * outerR));

        // Recessed well
        g2.setColor(HOLE_WELL);
        g2.fillOval((int) Math.round(p.x - innerR), (int) Math.round(p.y - innerR),
                (int) Math.round(2 * innerR), (int) Math.round(2 * innerR));

        // Subtle bottom inset shine
        g2.setColor(new Color(255, 255, 255, 140));
        g2.fillOval((int) Math.round(p.x - innerR * 0.6), (int) Math.round(p.y - innerR * 0.65),
                (int) Math.round(innerR * 0.5), (int) Math.round(innerR * 0.35));
    }

    private void drawSelectedCell(Graphics2D g2, Point p, double r) {
        float pulseAlpha = (float) (0.35 + 0.20 * Math.sin(pulsePhase));
        double haloR = r + 10 + 2 * Math.sin(pulsePhase);

        // Soft pulsating gold aura
        g2.setColor(new Color(SELECT_GLOW.getRed(), SELECT_GLOW.getGreen(), SELECT_GLOW.getBlue(), (int) (pulseAlpha * 255)));
        g2.fillOval((int) Math.round(p.x - haloR), (int) Math.round(p.y - haloR),
                (int) Math.round(2 * haloR), (int) Math.round(2 * haloR));

        // Crisp inner golden ring
        g2.setColor(SELECT_GLOW);
        g2.setStroke(new BasicStroke(3.2f));
        g2.drawOval((int) Math.round(p.x - r - 3), (int) Math.round(p.y - r - 3),
                (int) Math.round(2 * r + 6), (int) Math.round(2 * r + 6));
    }

    private void drawValidDestinations(Graphics2D g2, double r) {
        Stroke oldStroke = g2.getStroke();

        // 1. Draw normal hops (Blue #007AFF glowing target)
        for (Point pt : validHops) {
            Point p = toPixel(pt.x, pt.y);
            double hopR = r * 0.78;

            // Outer soft blue halo
            g2.setColor(new Color(HOP_COLOR.getRed(), HOP_COLOR.getGreen(), HOP_COLOR.getBlue(), 45));
            g2.fillOval((int) Math.round(p.x - hopR - 2), (int) Math.round(p.y - hopR - 2),
                    (int) Math.round(2 * hopR + 4), (int) Math.round(2 * hopR + 4));

            // Blue ring
            g2.setColor(HOP_COLOR);
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawOval((int) Math.round(p.x - hopR), (int) Math.round(p.y - hopR),
                    (int) Math.round(2 * hopR), (int) Math.round(2 * hopR));

            // Small center dot
            g2.setColor(new Color(HOP_COLOR.getRed(), HOP_COLOR.getGreen(), HOP_COLOR.getBlue(), 220));
            double dotR = r * 0.28;
            g2.fillOval((int) Math.round(p.x - dotR), (int) Math.round(p.y - dotR),
                    (int) Math.round(2 * dotR), (int) Math.round(2 * dotR));
        }

        // 2. Draw jumps (Violet #AF52DE glowing target with distinct double ring)
        for (Point pt : validJumps) {
            Point p = toPixel(pt.x, pt.y);
            double jumpR = r * 0.88;

            // Pulsing violet glow
            float pulse = (float) (0.25 + 0.15 * Math.sin(pulsePhase * 1.5));
            g2.setColor(new Color(JUMP_COLOR.getRed(), JUMP_COLOR.getGreen(), JUMP_COLOR.getBlue(), (int) (pulse * 255)));
            g2.fillOval((int) Math.round(p.x - jumpR - 4), (int) Math.round(p.y - jumpR - 4),
                    (int) Math.round(2 * jumpR + 8), (int) Math.round(2 * jumpR + 8));

            // Outer bright jump ring
            g2.setColor(JUMP_COLOR);
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawOval((int) Math.round(p.x - jumpR), (int) Math.round(p.y - jumpR),
                    (int) Math.round(2 * jumpR), (int) Math.round(2 * jumpR));

            // Inner ring indicating leap
            g2.setColor(new Color(JUMP_COLOR.getRed(), JUMP_COLOR.getGreen(), JUMP_COLOR.getBlue(), 190));
            double innerRingR = r * 0.48;
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawOval((int) Math.round(p.x - innerRingR), (int) Math.round(p.y - innerRingR),
                    (int) Math.round(2 * innerRingR), (int) Math.round(2 * innerRingR));

            // Concentric target center pip (distinct concentric target ◎)
            g2.setColor(new Color(JUMP_COLOR.getRed(), JUMP_COLOR.getGreen(), JUMP_COLOR.getBlue(), 240));
            double centerPipR = r * 0.22;
            g2.fillOval((int) Math.round(p.x - centerPipR), (int) Math.round(p.y - centerPipR),
                    (int) Math.round(2 * centerPipR), (int) Math.round(2 * centerPipR));
        }

        g2.setStroke(oldStroke);
    }

    private void recalculateValidDestinations() {
        validHops.clear();
        validJumps.clear();
        jumpPaths.clear();

        if (selectedRow == null || selectedCol == null || state == null) {
            return;
        }

        // 1. Normal hops (1 adjacent empty cell)
        for (int[] d : DIRECTIONS) {
            int toR = selectedRow + d[0];
            int toC = selectedCol + d[1];
            if (BoardState.isValidPosition(toR, toC) && !state.isOccupied(toR, toC)) {
                validHops.add(new Point(toR, toC));
            }
        }

        // 2. All Jump moves (single jump and multi-jump chains across all sides)
        Queue<List<Point>> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        Point startPt = new Point(selectedRow, selectedCol);
        queue.add(Collections.singletonList(startPt));
        visited.add(selectedRow + "," + selectedCol);

        while (!queue.isEmpty()) {
            List<Point> path = queue.poll();
            Point curr = path.get(path.size() - 1);

            for (int[] d : DIRECTIONS) {
                int midR = curr.x + d[0];
                int midC = curr.y + d[1];
                int landR = curr.x + d[0] * 2;
                int landC = curr.y + d[1] * 2;

                // Middle cell must be on board and occupied by any piece
                if (!BoardState.isValidPosition(midR, midC)) {
                    continue;
                }
                // Origin (selectedRow, selectedCol) is empty because the marble is in motion
                if (midR == selectedRow && midC == selectedCol) {
                    continue;
                }
                if (!state.isOccupied(midR, midC)) {
                    continue;
                }

                // Landing cell must be on board and empty
                if (!BoardState.isValidPosition(landR, landC)) {
                    continue;
                }
                // Cannot land back on origin
                if (landR == selectedRow && landC == selectedCol) {
                    continue;
                }
                if (state.isOccupied(landR, landC)) {
                    continue;
                }

                String key = landR + "," + landC;
                if (!visited.contains(key)) {
                    visited.add(key);
                    Point landPt = new Point(landR, landC);
                    validJumps.add(landPt);

                    List<Point> nextPath = new ArrayList<>(path);
                    nextPath.add(landPt);
                    jumpPaths.put(landPt, nextPath);
                    queue.add(nextPath);
                }
            }
        }
    }

    /**
     * Renders an attractive 3D glossy marble sphere with:
     * - Realistic directional drop shadow
     * - Spherical RadialGradient body
     * - Colored rim bevel
     * - Subsurface bounce light on the opposite edge
     * - Specular curved glass gloss reflection
     * - Pinpoint white sparkle
     */
    private void drawPiece(Graphics2D g2, Point p, double r, Color base, boolean mine, boolean elevated) {
        int shadowOffset = elevated ? 6 : 3;
        int shadowAlpha = elevated ? 140 : 100;

        // 1. Directional drop shadow
        g2.setColor(new Color(0, 0, 0, shadowAlpha));
        g2.fillOval((int) Math.round(p.x - r + 2), (int) Math.round(p.y - r + shadowOffset),
                (int) Math.round(2 * r), (int) Math.round(2 * r));

        // 2. Spherical RadialGradient body
        Color highlight = tint(base, 0.65f);
        Color shade1 = shade(base, 0.50f);
        Color shade2 = shade(base, 0.25f);

        RadialGradientPaint sphereGrad = new RadialGradientPaint(
                new Point2D.Double(p.x - r * 0.35, p.y - r * 0.38),
                (float) (r * 1.45),
                new float[]{0f, 0.35f, 0.80f, 1f},
                new Color[]{highlight, base, shade1, shade2}
        );

        g2.setPaint(sphereGrad);
        g2.fillOval((int) Math.round(p.x - r), (int) Math.round(p.y - r),
                (int) Math.round(2 * r), (int) Math.round(2 * r));

        // 3. Subsurface bounce light on lower-right edge (creates true glass marble depth)
        Color bounceColor = tint(base, 0.40f);
        g2.setColor(new Color(bounceColor.getRed(), bounceColor.getGreen(), bounceColor.getBlue(), 60));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawArc((int) Math.round(p.x - r + 2), (int) Math.round(p.y - r + 2),
                (int) Math.round(2 * r - 4), (int) Math.round(2 * r - 4), 280, 80);

        // 4. Subtle colored outer rim
        g2.setColor(mine ? new Color(SELECT_GLOW.getRed(), SELECT_GLOW.getGreen(), SELECT_GLOW.getBlue(), 180)
                : new Color(0, 0, 0, 90));
        g2.setStroke(new BasicStroke(mine ? 2.2f : 1.2f));
        g2.drawOval((int) Math.round(p.x - r), (int) Math.round(p.y - r),
                (int) Math.round(2 * r), (int) Math.round(2 * r));

        // 5. Primary curved glass gloss highlight (top-left)
        g2.setColor(new Color(255, 255, 255, 185));
        double glossW = r * 0.65;
        double glossH = r * 0.36;
        g2.fill(new Ellipse2D.Double(p.x - r * 0.52, p.y - r * 0.62, glossW, glossH));

        // 6. Pinpoint white specular sparkle
        g2.setColor(new Color(255, 255, 255, 240));
        double sparkR = Math.max(r * 0.12, 2.0);
        g2.fillOval((int) Math.round(p.x - r * 0.36), (int) Math.round(p.y - r * 0.46),
                (int) Math.round(sparkR), (int) Math.round(sparkR));
    }

    private Color tint(Color c, float factor) {
        int r = (int) (c.getRed() + (255 - c.getRed()) * factor);
        int g = (int) (c.getGreen() + (255 - c.getGreen()) * factor);
        int b = (int) (c.getBlue() + (255 - c.getBlue()) * factor);
        return new Color(Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }

    private Color shade(Color c, float factor) {
        int r = (int) (c.getRed() * factor);
        int g = (int) (c.getGreen() * factor);
        int b = (int) (c.getBlue() * factor);
        return new Color(Math.max(0, r), Math.max(0, g), Math.max(0, b));
    }

    private void drawBoardCaption(Graphics2D g2) {
        if (currentPlayer == null) return;

        boolean isMine = currentPlayer.equals(myUsername);
        String text = isMine ? "YOUR TURN" : ("TURN: " + currentPlayer);
        Color dotCol = playerColors.getOrDefault(currentPlayer, CANDY_PURPLE);

        Font old = g2.getFont();
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));

        FontMetrics fm = g2.getFontMetrics();
        int dotSize = 9;
        int width = fm.stringWidth(text) + dotSize + 34;
        int x = (getWidth() - width) / 2;
        int y = getHeight() - 14;
        int pillY = y - fm.getAscent() - 2;
        int pillH = fm.getHeight() + 6;

        // Soft oceanic drop shadow
        g2.setColor(new Color(0x0A, 0x25, 0x40, 22));
        g2.fillRoundRect(x - 1, pillY + 2, width + 2, pillH, pillH, pillH);

        // Frosted ice-aqua pill
        GradientPaint pillGrad = new GradientPaint(0, pillY, new Color(0xF2, 0xFB, 0xFF, 245),
                0, pillY + pillH, new Color(0xD8, 0xF1, 0xFD, 245));
        g2.setPaint(pillGrad);
        g2.fillRoundRect(x, pillY, width, pillH, pillH, pillH);

        // Border: Ocean Azure if my turn, else pale water border
        g2.setColor(isMine ? CANDY_PURPLE : new Color(0x7D, 0xD3, 0xFC));
        g2.setStroke(new BasicStroke(isMine ? 1.8f : 1.3f));
        g2.drawRoundRect(x, pillY, width, pillH, pillH, pillH);

        // Team marble dot
        int dx = x + 11;
        int dy = pillY + (pillH - dotSize) / 2;
        g2.setColor(dotCol);
        g2.fillOval(dx, dy, dotSize, dotSize);
        g2.setColor(new Color(255, 255, 255, 190));
        g2.fillOval(dx + 2, dy + 2, 3, 3);

        // High contrast navy text
        g2.setColor(isMine ? CANDY_PURPLE : new Color(0x0A, 0x25, 0x40));
        g2.drawString(text, dx + dotSize + 8, y + 1);

        g2.setFont(old);
    }

    private void handleClick(int x, int y) {
        if (!interactive || isAnimating || myUsername == null || currentPlayer == null) {
            return;
        }

        int[] cell = nearestValidCell(x, y);
        if (cell == null) {
            return;
        }

        int row = cell[0];
        int col = cell[1];

        if (selectedRow == null) {
            String occupant = state.getOccupant(row, col);

            if (myUsername.equals(occupant) && myUsername.equals(currentPlayer)) {
                selectedRow = row;
                selectedCol = col;
                recalculateValidDestinations();
                if (!pulseTimer.isRunning()) pulseTimer.start();
                if (soundListener != null) soundListener.onMarbleSelected();
                repaint();
            }
            return;
        }

        if (selectedRow == row && selectedCol == col) {
            selectedRow = null;
            selectedCol = null;
            validHops.clear();
            validJumps.clear();
            pulseTimer.stop();
            repaint();
            return;
        }

        String occupant = state.getOccupant(row, col);
        if (myUsername.equals(occupant)) {
            // Clicked another own piece: seamlessly switch selection
            selectedRow = row;
            selectedCol = col;
            recalculateValidDestinations();
            if (!pulseTimer.isRunning()) pulseTimer.start();
            if (soundListener != null) soundListener.onMarbleSelected();
            repaint();
            return;
        }

        // Verify that the clicked cell is one of the valid destinations (hop or jump)
        boolean isValidDestination = false;
        for (Point p : validHops) {
            if (p.x == row && p.y == col) {
                isValidDestination = true;
                break;
            }
        }
        if (!isValidDestination) {
            for (Point p : validJumps) {
                if (p.x == row && p.y == col) {
                    isValidDestination = true;
                    break;
                }
            }
        }

        int fromR = selectedRow;
        int fromC = selectedCol;
        Point destPt = new Point(row, col);
        List<Point> chosenPath = jumpPaths.get(destPt);

        // If a jump was clicked with cached path, save it so setLastMove gets the exact path
        if (chosenPath != null) {
            this.pendingMovePath = new ArrayList<>(chosenPath);
        } else {
            this.pendingMovePath = null;
        }

        // Clear selection state
        selectedRow = null;
        selectedCol = null;
        validHops.clear();
        validJumps.clear();
        jumpPaths.clear();
        pulseTimer.stop();
        repaint();

        // Immediately perform move if a valid highlighted destination was clicked
        if (isValidDestination && moveListener != null) {
            moveListener.onMoveRequested(fromR, fromC, row, col);
        } else if (!isValidDestination && soundListener != null) {
            soundListener.onInvalidClick();
        }
    }

    private int[] nearestValidCell(int x, int y) {
        double cs = cellSize();
        double best = Double.MAX_VALUE;
        int[] bestCell = null;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (!BoardState.isValidPosition(row, col)) {
                    continue;
                }

                Point p = toPixel(row, col);
                double dist = Point.distance(p.x, p.y, x, y);

                if (dist < best) {
                    best = dist;
                    bestCell = new int[]{row, col};
                }
            }
        }

        return best <= cs * 0.55 ? bestCell : null;
    }
}
