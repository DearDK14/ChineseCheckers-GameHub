package client;

import model.BoardState;
import network.GameClient;
import network.ServerListener;
import server.games.chinesecheckers.Board;
import server.games.chinesecheckers.ChineseCheckersGame;
import server.games.chinesecheckers.MoveValidator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modern Swing GUI client for GameHub Chinese Checkers • Deluxe Edition.
 *
 * Navigation flow:
 * SPLASH -> MAIN_MENU -> (PLAY_MENU / SETTINGS)
 * PLAY_MENU -> (AI_DIFFICULTY / CONNECT / LOBBY)
 * LOBBY -> ROOM -> GAME
 *
 * Game screen layout:
 * 6 fixed player positions arranged around the central star board:
 * P1: Top (Corner 0)
 * P2: Top-Right (Corner 1)
 * P3: Bottom-Right (Corner 2)
 * P4: Bottom (Corner 3)
 * P5: Bottom-Left (Corner 4)
 * P6: Top-Left (Corner 5)
 */
public class ChineseCheckersClient extends JFrame implements ServerListener {

    // 7 Core Candy-Style UI Accent Colors
    public static final Color CANDY_RED    = new Color(0xF44336); // #F44336 (Red)
    public static final Color CANDY_ORANGE = new Color(0xFF8A00); // #FF8A00 (Orange)
    public static final Color CANDY_YELLOW = new Color(0xFFD21F); // #FFD21F (Yellow)
    public static final Color CANDY_GREEN  = new Color(0x45C85A); // #45C85A (Green)
    public static final Color CANDY_CYAN   = new Color(0x20BFEF); // #20BFEF (Cyan)
    public static final Color CANDY_PURPLE = new Color(0x8E44E8); // #8E44E8 (Purple)
    public static final Color CANDY_PINK   = new Color(0xFF5FA2); // #FF5FA2 (Pink)

    // Compatibility aliases
    public static final Color RAINBOW_RED    = CANDY_RED;
    public static final Color RAINBOW_ORANGE = CANDY_ORANGE;
    public static final Color RAINBOW_YELLOW = CANDY_YELLOW;
    public static final Color RAINBOW_GREEN  = CANDY_GREEN;
    public static final Color RAINBOW_BLUE   = CANDY_CYAN;
    public static final Color RAINBOW_INDIGO = CANDY_PURPLE;
    public static final Color RAINBOW_VIOLET = CANDY_PINK;

    // Candy Hover Variants (soft cheerful lightening)
    public static final Color RED_HOVER      = new Color(0xF86054);
    public static final Color ORANGE_HOVER   = new Color(0xFFA033);
    public static final Color YELLOW_HOVER   = new Color(0xFFDC4D);
    public static final Color GREEN_HOVER    = new Color(0x5DD471);
    public static final Color CYAN_HOVER     = new Color(0x45CDF2);
    public static final Color PURPLE_HOVER   = new Color(0xA364EC);
    public static final Color PINK_HOVER     = new Color(0xFF7CB5);

    // Compatibility hover aliases
    public static final Color BLUE_HOVER     = CYAN_HOVER;
    public static final Color INDIGO_HOVER   = PURPLE_HOVER;
    public static final Color VIOLET_HOVER   = PINK_HOVER;

    // Main Window Background Colors - Bright Light-Blue (#BDEBFF)
    private static final Color BG            = new Color(0xBD, 0xEB, 0xFF); // Primary Bright Light-Blue #BDEBFF
    private static final Color BG_ALT        = new Color(0xA8, 0xE4, 0xFF); // Variation Light-Blue #A8E4FF
    private static final Color PANEL         = new Color(0xFF, 0xFF, 0xFF); // Clean White Cards
    private static final Color PANEL_LIGHT   = new Color(0xF0, 0xF9, 0xFF); // Soft Ice-Blue Tinted Card Surface
    private static final Color PANEL_BORDER  = new Color(0x7D, 0xD3, 0xFC); // Sky-Blue Border
    private static final Color TEXT          = new Color(0x0F, 0x17, 0x2A); // Dark Slate Black Text
    private static final Color MUTED         = new Color(0x47, 0x55, 0x69); // Slate Muted Secondary Text

    // Semantic mappings
    private static final Color ACCENT        = CANDY_PURPLE;
    private static final Color ACCENT_DARK   = CANDY_PINK;
    private static final Color PRIMARY_BTN   = CANDY_PURPLE;
    private static final Color PRIMARY_BTN_HOVER = PURPLE_HOVER;
    private static final Color SECONDARY_BTN = new Color(0xFFFFFF);
    private static final Color SECONDARY_BTN_HOVER = new Color(0xFFEDE0);
    private static final Color TEAL_BTN      = CANDY_CYAN;
    private static final Color TEAL_BTN_HOVER = CYAN_HOVER;
    private static final Color SUCCESS       = CANDY_GREEN;
    private static final Color DANGER        = CANDY_RED;

    // AI Difficulty colors
    private static final Color EASY_COLOR    = CANDY_GREEN;
    private static final Color EASY_HOVER    = GREEN_HOVER;
    private static final Color MEDIUM_COLOR  = CANDY_ORANGE;
    private static final Color MEDIUM_HOVER  = ORANGE_HOVER;
    private static final Color HARD_COLOR    = CANDY_RED;
    private static final Color HARD_HOVER    = RED_HOVER;

    // Game Control button colors (defined by specification)
    public static final Color CTRL_UNDO      = CANDY_CYAN;   // #20BFEF
    public static final Color CTRL_HINT      = CANDY_YELLOW; // #FFD21F
    public static final Color CTRL_CHAT      = CANDY_PINK;   // #FF5FA2
    public static final Color CTRL_PAUSE     = CANDY_PURPLE; // #8E44E8
    public static final Color CTRL_CONTINUE  = CANDY_GREEN;  // #45C85A
    public static final Color CTRL_RESET     = CANDY_ORANGE; // #FF8A00
    public static final Color CTRL_EXIT      = CANDY_RED;    // #F44336

    private static final Font HERO_FONT = new Font("SansSerif", Font.BOLD, 32);
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 24);
    private static final Font SECTION_FONT = new Font("SansSerif", Font.BOLD, 17);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font BUTTON_FONT = new Font("SansSerif", Font.BOLD, 15);

    private static final String[] COLOR_NAMES = {
            "Red", "Blue", "Green", "Yellow", "Purple", "Orange"
    };

    private static final String[] SLOT_NAMES = {
            "P1 • Top",
            "P2 • Top-Right",
            "P3 • Bottom-Right",
            "P4 • Bottom",
            "P5 • Bottom-Left",
            "P6 • Top-Left"
    };

    // Official Chinese Checkers corner positions per player count
    private static final Map<Integer, int[]> CORNERS_BY_PLAYER_COUNT = Map.of(
            2, new int[] {0, 3},
            3, new int[] {0, 2, 4},
            4, new int[] {0, 1, 3, 4},
            5, new int[] {0, 1, 2, 3, 4},
            6, new int[] {0, 1, 2, 3, 4, 5}
    );

    // Screen IDs
    private static final String SPLASH = "splash";
    private static final String MAIN_MENU = "main_menu";
    private static final String PLAY_MENU = "play_menu";
    private static final String AI_DIFFICULTY = "ai_difficulty";
    private static final String SETTINGS = "settings";
    private static final String AUTH = "auth";
    private static final String LOGIN = "login";
    private static final String REGISTER = "register";
    private static final String CONNECT = "connect";
    private static final String LOBBY = "lobby";
    private static final String ROOM = "room";
    private static final String GAME = "game";

    private GameClient client;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JLabel statusBar = new JLabel(" ");

    // ---- Audio & UI Settings State ----
    private boolean soundFxEnabled = true;
    private boolean musicEnabled = false;
    private int audioVolume = 80;
    private boolean animationsEnabled = true;

    // ---- Navigation State ----
    private String selectedDifficulty = "MEDIUM";
    private String authReturnScreen = SETTINGS;
    private String connectReturnScreen = PLAY_MENU;
    private final JLabel aiDifficultySelectionLabel = new JLabel("Selected Difficulty: MEDIUM");

    // ---- AI Game & Animation State ----
    private boolean isAiMode = false;
    private String aiDifficulty = "MEDIUM";
    private ChineseCheckersGame aiGame;
    private boolean isAiThinking = false;
    private final Timer aiThinkingDotsTimer;
    private int aiThinkingDotCount = 0;
    private Timer aiDelayTimer;

    // ---- 30-Second Turn Timer & Game Time State ----
    private static final int TURN_TIME_LIMIT_SECONDS = 30;
    private int turnSecondsRemaining = TURN_TIME_LIMIT_SECONDS;
    private Timer turnCountdownTimer;
    private long gameStartTimeMillis = 0;
    private Timer totalGameTimer;
    private boolean isGameActive = false;
    private String currentActivePlayerName = "";

    // ---- Game HUD Components ----
    private final JLabel hudBadgeLabel = new JLabel("[AI MODE • 🟡 MEDIUM]");
    private final JLabel gameTimeLabel = new JLabel("MATCH TIME 00:00");

    // ---- East Panel HUD Components ----
    private final JLabel eastTurnBadgeLabel = new JLabel("● YOUR TURN", SwingConstants.CENTER);
    private final JLabel eastTurnPlayerLabel = new JLabel("Player 1", SwingConstants.CENTER);
    private final JLabel eastTurnTimerLabel = new JLabel("30s", SwingConstants.CENTER);
    private final JLabel eastMatchTimeLabel = new JLabel("⏱ 00:00");
    private final JLabel eastMoveCountLabel = new JLabel("♟ Moves: 0");
    private final JLabel eastStatusNoticeLabel = new JLabel("Tap piece to move");
    private int totalMovesInGame = 0;

    // ---- 6 Player Positions Around the Board ----
    // 0=P1 (Top), 1=P2 (Top-Right), 2=P3 (Bottom-Right), 3=P4 (Bottom), 4=P5 (Bottom-Left), 5=P6 (Top-Left)
    private final JPanel[] playerSlots = new JPanel[6];

    // ---- Settings Status Labels ----
    private final JLabel settingsAccountLabel = new JLabel("Account: Guest (Not Logged In)");
    private final JLabel settingsServerLabel = new JLabel("Server: Disconnected");
    private final JButton settingsLogoutButton = createGameButton("LOG OUT", DANGER, RED_HOVER, 280, 44);

    // ---- Home Screen Header Badges ----
    private final JLabel homeServerStatusBadge = new JLabel("● OFFLINE");
    private final JPanel homeAccountPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

    // ---- Connect Screen Components ----
    private final JTextField hostField = new JTextField("localhost", 12);
    private final JTextField portField = new JTextField("5000", 5);
    private final JTextField connectUserField = new JTextField(12);
    private final JPasswordField connectPassField = new JPasswordField(12);
    private final JLabel connectStatusBadge = new JLabel("● Disconnected");

    // ---- Login Screen Components ----
    private final JTextField loginUserField = new JTextField(14);
    private final JPasswordField loginPassField = new JPasswordField(14);
    private final JLabel loginErrorLabel = new JLabel(" ");

    // ---- Register Screen Components ----
    private final JTextField regUserField = new JTextField(14);
    private final JPasswordField regPassField = new JPasswordField(14);
    private final JPasswordField regConfirmPassField = new JPasswordField(14);
    private final JLabel regErrorLabel = new JLabel(" ");

    // ---- Auth Screen (Legacy / Shared) ----
    private final JTextField usernameField = new JTextField(14);
    private final JPasswordField passwordField = new JPasswordField(14);

    // ---- Lobby Screen Components ----
    private final DefaultListModel<String> onlinePlayersModel = new DefaultListModel<>();
    private final DefaultListModel<model.RoomInfo> availableRoomsModel = new DefaultListModel<>();
    private final JList<model.RoomInfo> availableRoomsList = new JList<>(availableRoomsModel);
    private final JComboBox<Integer> maxPlayersBox = new JComboBox<>(new Integer[] {2, 3, 4, 5, 6});
    private final JTextField createRoomNameField = new JTextField("Battle Room", 12);
    private final JTextField joinRoomField = new JTextField(10);
    private final JLabel lobbyUserProfileLabel = new JLabel("👤 Guest");
    private final JLabel lobbyConnectionLabel = new JLabel("● Disconnected");

    // ---- Room Screen Components ----
    private String currentRoomName = "";
    private final JLabel roomIdLabel = new JLabel();
    private final JLabel roomNameHeadingLabel = new JLabel("ROOM: ");
    private final JLabel roomStatusLabel = new JLabel();
    private final JLabel roomCapacityLabel = new JLabel("Players: 1 / 6");
    private final JPanel roomPlayerSlotsContainer = new JPanel();
    private final JLabel roomWaitingStatusMsg = new JLabel("Waiting for host to start...");
    private final DefaultListModel<String> roomPlayersModel = new DefaultListModel<>();
    private final JButton startRoomButton = new JButton("Start Game");

    // ---- Game Screen ----
    private final BoardPanel boardPanel = new BoardPanel();

    // ---- Reconnect State ----
    private String sessionId;
    private String lastHost = "localhost";
    private int lastPort = 5000;
    private javax.swing.Timer reconnectTimer;
    private int reconnectAttempt;
    private static final int MAX_RECONNECT_ATTEMPTS = 8;

    // ---- Session State ----
    private String myUsername;
    private String currentRoomId;
    private boolean isHost;
    private List<String> currentRoomPlayers = new ArrayList<>();
    private BoardState lastBoardState = BoardState.parse(null);

    public ChineseCheckersClient() {
        super("Chinese Checkers • Deluxe Edition");

        // Custom window closing handling to confirm exit during active game
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleApplicationClosing();
            }
        });

        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        cards.setBackground(BG);

        // Animated dots timer for "AI THINKING..."
        aiThinkingDotsTimer = new Timer(280, e -> {
            if (isAiThinking) {
                aiThinkingDotCount = (aiThinkingDotCount + 1) % 4;
                String dots = ".".repeat(aiThinkingDotCount);
                updateAiThinkingStatus("Thinking" + dots);
            }
        });

        // Register all navigation screens in CardLayout
        cards.add(buildSplashPanel(), SPLASH);
        cards.add(buildMainMenuPanel(), MAIN_MENU);
        cards.add(buildPlayMenuPanel(), PLAY_MENU);
        cards.add(buildAiDifficultyPanel(), AI_DIFFICULTY);
        cards.add(buildSettingsPanel(), SETTINGS);
        cards.add(buildConnectPanel(), CONNECT);
        cards.add(buildLoginPanel(), LOGIN);
        cards.add(buildRegisterPanel(), REGISTER);
        cards.add(buildAuthPanel(), AUTH);
        cards.add(buildLobbyPanel(), LOBBY);
        cards.add(buildRoomPanel(), ROOM);
        cards.add(buildGamePanel(), GAME);

        add(cards, BorderLayout.CENTER);

        // Status bar at footer
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusBar.setForeground(MUTED);
        statusBar.setBackground(BG_ALT);
        statusBar.setOpaque(true);
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, PANEL_BORDER),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        add(statusBar, BorderLayout.SOUTH);

        setMinimumSize(new Dimension(960, 800));
        setSize(1080, 850);
        setLocationRelativeTo(null);

        // Start directly on Splash Screen
        cardLayout.show(cards, SPLASH);
    }

    // ------------------------------------------------------------------
    // Custom Visual Components & Settings Gear Button
    // ------------------------------------------------------------------

    private static class UserAvatarIcon extends JPanel {
        private final String text;
        private final int size;

        public UserAvatarIcon(String username, int size) {
            this.text = (username != null && !username.isBlank())
                    ? username.substring(0, 1).toUpperCase() : "?";
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(CANDY_PURPLE);
            g2.fillOval(1, 1, size - 2, size - 2);

            g2.setColor(CANDY_YELLOW);
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawOval(1, 1, size - 2, size - 2);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, (int) (size * 0.52))));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (size - fm.stringWidth(text)) / 2;
            int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, tx, ty);
            g2.dispose();
        }
    }

    private static class RoomCardRenderer extends JPanel implements ListCellRenderer<model.RoomInfo> {
        private final JLabel nameLabel = new JLabel();
        private final JLabel detailsLabel = new JLabel();
        private final JLabel statusPill = new JLabel();
        private final JLabel playersPill = new JLabel();

        public RoomCardRenderer() {
            setLayout(new BorderLayout(8, 4));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, PANEL_BORDER),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));

            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            nameLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
            nameLabel.setForeground(TEXT);
            top.add(nameLabel, BorderLayout.WEST);

            JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            badges.setOpaque(false);
            playersPill.setFont(new Font("SansSerif", Font.BOLD, 11));
            playersPill.setForeground(CANDY_PURPLE);
            statusPill.setFont(new Font("SansSerif", Font.BOLD, 11));
            badges.add(playersPill);
            badges.add(statusPill);
            top.add(badges, BorderLayout.EAST);

            detailsLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            detailsLabel.setForeground(MUTED);

            add(top, BorderLayout.NORTH);
            add(detailsLabel, BorderLayout.SOUTH);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends model.RoomInfo> list, model.RoomInfo room, int index, boolean isSelected, boolean cellHasFocus) {
            if (room != null) {
                nameLabel.setText("⚔ " + room.getRoomName() + "  [" + room.getRoomId() + "]");
                detailsLabel.setText("Host: @" + room.getHost() + "   •   Mode: Chinese Checkers");
                playersPill.setText("👥 " + room.getPlayerCount() + " / " + room.getMaxPlayers());

                boolean isWaiting = "WAITING".equalsIgnoreCase(room.getStatus());
                statusPill.setText(isWaiting ? "● WAITING" : "● PLAYING");
                statusPill.setForeground(isWaiting ? CANDY_GREEN : CANDY_ORANGE);
            }

            if (isSelected) {
                setBackground(new Color(0xEDE9FE));
            } else {
                setBackground(index % 2 == 0 ? Color.WHITE : new Color(0xFFFAF5));
            }
            return this;
        }
    }

    public static class CircularGearButton extends JButton {
        private boolean isHovered = false;
        private double rotationAngle = 0;
        private Timer rotateTimer;

        public CircularGearButton(int size, Runnable action) {
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setToolTipText("Settings & Preferences");

            rotateTimer = new Timer(30, e -> {
                if (isHovered) {
                    rotationAngle += 0.08;
                    repaint();
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    rotateTimer.start();
                    repaint();
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    rotateTimer.stop();
                    rotationAngle = 0;
                    repaint();
                }
            });

            if (action != null) {
                addActionListener(e -> action.run());
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight());
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            int r = size / 2 - 3;

            // Drop shadow
            g2.setColor(new Color(0, 0, 0, isHovered ? 40 : 25));
            g2.fillOval(cx - r + 1, cy - r + 2, r * 2, r * 2);

            // Circular background
            g2.setColor(isHovered ? CANDY_PURPLE : Color.WHITE);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            g2.setColor(CANDY_PURPLE);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            // Draw gear icon rotated
            Graphics2D gIcon = (Graphics2D) g2.create();
            gIcon.translate(cx, cy);
            gIcon.rotate(rotationAngle);
            gIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, (int) (size * 0.52)));
            FontMetrics fm = gIcon.getFontMetrics();
            String icon = "⚙";
            int tx = -fm.stringWidth(icon) / 2;
            int ty = fm.getAscent() / 2 - 2;

            gIcon.setColor(isHovered ? Color.WHITE : CANDY_PURPLE);
            gIcon.drawString(icon, tx, ty);
            gIcon.dispose();

            g2.dispose();
        }
    }

    private JButton createSettingsGearButton() {
        return new CircularGearButton(40, this::showSettingsDialog);
    }

    private JPanel wrapWithGear(JPanel content) {
        CandyWorldBackgroundPanel wrapper = new CandyWorldBackgroundPanel(new BorderLayout());
        content.setOpaque(false);
        wrapper.add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 10));
        bottom.setOpaque(false);
        bottom.add(createSettingsGearButton());
        wrapper.add(bottom, BorderLayout.SOUTH);
        return wrapper;
    }

    public static class CandyPillButton extends JButton {
        private final Color color1;
        private final Color color2;
        private boolean isHovered = false;
        private boolean isPressed = false;

        public CandyPillButton(String text, Color color1, Color color2, int width, int height) {
            super(text);
            this.color1 = color1;
            this.color2 = color2;
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setFont(new Font("SansSerif", Font.BOLD, 18));
            setForeground(Color.WHITE);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    isPressed = false;
                    repaint();
                }
                @Override
                public void mousePressed(MouseEvent e) {
                    isPressed = true;
                    repaint();
                }
                @Override
                public void mouseReleased(MouseEvent e) {
                    isPressed = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = h;
            int pressOffset = isPressed ? 2 : 0;

            // Soft drop shadow
            if (!isPressed) {
                g2.setColor(new Color(0, 0, 0, isHovered ? 45 : 28));
                g2.fillRoundRect(2, 4, w - 4, h - 4, arc, arc);
            }

            // Button body gradient
            Color c1 = isHovered ? tint(color1, 0.15f) : color1;
            Color c2 = isHovered ? tint(color2, 0.15f) : color2;
            GradientPaint gp = new GradientPaint(0, pressOffset, c1, w, h + pressOffset, c2);
            g2.setPaint(gp);
            g2.fillRoundRect(0, pressOffset, w, h - 2, arc, arc);

            // Specular gloss
            g2.setPaint(new GradientPaint(0, pressOffset, new Color(255, 255, 255, 115),
                    0, h / 2 + pressOffset, new Color(255, 255, 255, 10)));
            g2.fillRoundRect(2, 1 + pressOffset, w - 4, h / 2, arc, arc);

            // Subtle white border
            g2.setColor(new Color(255, 255, 255, isHovered ? 140 : 85));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(1, pressOffset + 1, w - 2, h - 3, arc, arc);

            // Text
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h + fm.getAscent() - fm.getDescent()) / 2 + pressOffset;

            // Shadow
            g2.setColor(new Color(0, 0, 0, 80));
            g2.drawString(getText(), tx, ty + 1);

            g2.setColor(Color.WHITE);
            g2.drawString(getText(), tx, ty);

            g2.dispose();
        }
    }

    public static class CandyTitleLogo extends JPanel {
        public CandyTitleLogo() {
            setPreferredSize(new Dimension(540, 80));
            setMaximumSize(new Dimension(580, 84));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int cx = w / 2;

            Font titleFont = new Font("Arial Rounded MT Bold", Font.BOLD, 36);
            g2.setFont(titleFont);
            FontMetrics fm = g2.getFontMetrics();
            String title = "CHINESE CHECKERS";
            int tw = fm.stringWidth(title);
            int tx = cx - tw / 2;
            int ty = 44;

            // 3D Shadow layers
            g2.setColor(new Color(0x3B, 0x12, 0x66, 120));
            g2.drawString(title, tx + 1, ty + 4);
            g2.setColor(new Color(0x5B, 0x1A, 0x99));
            g2.drawString(title, tx, ty + 2);

            // Vibrant Purple to Pink gradient
            GradientPaint grad = new GradientPaint(
                    tx, ty - fm.getAscent(), CANDY_PURPLE,
                    tx, ty, CANDY_PINK
            );
            g2.setPaint(grad);
            g2.drawString(title, tx, ty);

            // Top highlight
            g2.setColor(new Color(255, 255, 255, 90));
            g2.drawString(title, tx, ty - 1);

            // Subtitle
            Font subFont = new Font("SansSerif", Font.BOLD, 13);
            g2.setFont(subFont);
            FontMetrics sfm = g2.getFontMetrics();
            String sub = "★   JUMP  •  PLAN  •  CONQUER   ★";
            int stw = sfm.stringWidth(sub);
            int stx = cx - stw / 2;
            int sty = 68;

            g2.setColor(new Color(0x3B, 0x12, 0x66, 60));
            g2.drawString(sub, stx + 1, sty + 1);
            g2.setColor(CANDY_ORANGE);
            g2.drawString(sub, stx, sty);

            g2.dispose();
        }
    }

    public static class HomeCenterStarBoard extends JPanel {
        private double glowTime = 0.0;
        private Timer glowTimer;

        public HomeCenterStarBoard(int width, int height) {
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
            setOpaque(false);
            glowTimer = new Timer(38, e -> {
                glowTime += 0.05;
                if (isShowing()) {
                    repaint();
                }
            });
            glowTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h / 2;

            int bw = Math.min(w - 16, 360);
            int bh = Math.min(h - 16, 250);

            // 1. Soft Dimensional Drop Shadow
            g2.setColor(new Color(15, 23, 42, 35));
            g2.fillRoundRect(cx - bw / 2, cy - bh / 2 + 8, bw, bh, 34, 34);

            // 2. Colorful Board Plate (crisp surface with subtle depth)
            GradientPaint boardPlate = new GradientPaint(
                    cx, cy - bh / 2, Color.WHITE,
                    cx, cy + bh / 2, new Color(0xF0, 0xF7, 0xFF)
            );
            g2.setPaint(boardPlate);
            g2.fillRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

            // 3. Colorful double rim: Purple outer border (#8E44E8) + Cyan inner accent (#20BFEF)
            g2.setColor(CANDY_PURPLE);
            g2.setStroke(new BasicStroke(2.8f));
            g2.drawRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

            g2.setColor(new Color(0x20, 0xBF, 0xEF, 120));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(cx - bw / 2 + 3, cy - bh / 2 + 3, bw - 6, bh - 6, 30, 30);

            // 4. Draw central 6-point star board with 121 cells
            double cs = Math.min(bw / 15.5, bh / 14.8);
            double originY = (cy - (BoardState.rows() - 1) * cs * 0.866 / 2.0);
            double hr = cs * 0.38;

            Color holeWell = new Color(0xE2, 0xEE, 0xF9);
            Color holeRim = new Color(0xBA, 0xE6, 0xFD);

            for (int r = 0; r < BoardState.rows(); r++) {
                for (int c = 0; c < BoardState.cols(); c++) {
                    if (!BoardState.isValidPosition(r, c)) continue;

                    double px = cx + (c - 12) * (cs / 2.0);
                    double py = originY + r * cs * 0.866;

                    // Hole well
                    g2.setColor(holeWell);
                    g2.fill(new Ellipse2D.Double(px - hr, py - hr, hr * 2, hr * 2));
                    g2.setColor(holeRim);
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.draw(new Ellipse2D.Double(px - hr, py - hr, hr * 2, hr * 2));

                    // Starting Corner Marbles
                    int corner = getStartingCorner(r, c);
                    if (corner >= 0 && corner < BoardPanel.PALETTE.length) {
                        Color mCol = BoardPanel.PALETTE[corner];
                        double mr = hr * 0.94;

                        // Marble 3D sphere
                        Color hi = tint(mCol, 0.65f);
                        Color sh = shade(mCol, 0.40f);
                        RadialGradientPaint rgp = new RadialGradientPaint(
                                new Point2D.Double(px - mr * 0.35, py - mr * 0.38),
                                (float) (mr * 1.45),
                                new float[]{0f, 0.40f, 1f},
                                new Color[]{hi, mCol, sh}
                        );
                        g2.setPaint(rgp);
                        g2.fill(new Ellipse2D.Double(px - mr, py - mr, mr * 2, mr * 2));

                        // Specular highlight
                        g2.setColor(new Color(255, 255, 255, 185));
                        g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 2 / 3, mr * 2 / 3, mr / 3));
                    }
                }
            }

            // 5. Subtle ambient glow along border
            float glowAlpha = (float) ((Math.sin(glowTime) + 1.0) / 2.0 * 0.15f + 0.05f);
            g2.setColor(new Color(142, 68, 232, (int) (glowAlpha * 255)));
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawRoundRect(cx - bw / 2 + 2, cy - bh / 2 + 2, bw - 4, bh - 4, 32, 32);

            g2.dispose();
        }

        private int getStartingCorner(int r, int c) {
            if (r <= 3) return 0;
            if (r >= 13) return 3;
            if (r <= 7 && c <= 6) return 5;
            if (r <= 7 && c >= 18) return 1;
            if (r >= 9 && c <= 6) return 4;
            if (r >= 9 && c >= 18) return 2;
            return -1;
        }
    }

    public static class CandyWorldBackgroundPanel extends JPanel {
        private double animTime = 0.0;
        private Timer ambientTimer;
        private static final Color[] BG_MARBLE_COLORS = {
                CANDY_PURPLE, // #8E44E8
                CANDY_PINK,   // #FF5FA2
                CANDY_CYAN,   // #20BFEF
                CANDY_GREEN,  // #45C85A
                CANDY_ORANGE, // #FF8A00
                CANDY_YELLOW  // #FFD21F
        };

        public CandyWorldBackgroundPanel() {
            this(new BorderLayout());
        }

        public CandyWorldBackgroundPanel(LayoutManager layout) {
            super(layout);
            setOpaque(true);
            setBackground(BG);
            ambientTimer = new Timer(33, e -> {
                animTime += 0.035;
                if (isShowing()) {
                    repaint();
                }
            });
            ambientTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = getWidth();
            int h = getHeight();

            // 1. Primary Bright Light-Blue (#BDEBFF) to Subtle Variation (#A8E4FF)
            GradientPaint base = new GradientPaint(
                    0, 0, new Color(0xBD, 0xEB, 0xFF),
                    0, h, new Color(0xA8, 0xE4, 0xFF)
            );
            g2.setPaint(base);
            g2.fillRect(0, 0, w, h);

            // 2. Soft curved colorful bottom hills/waves (NO clouds)
            drawColorfulHills(g2, w, h, animTime);

            // 3. Floating saturated Chinese Checkers pieces around sides
            drawFloatingMarbles(g2, w, h, animTime);

            // 4. Small colorful floating dots / circles
            drawFloatingColorDots(g2, w, h, animTime);

            // 5. Sparkling Gold & Purple 4-point stars
            drawSparkles(g2, w, h, animTime);

            g2.dispose();
        }

        private void drawColorfulHills(Graphics2D g2, int w, int h, double t) {
            // Layer 1: Vibrant Cyan-Blue wave (#38BDF8)
            g2.setColor(new Color(0x38, 0xBD, 0xF8, 140));
            Path2D.Double p1 = new Path2D.Double();
            p1.moveTo(0, h);
            p1.lineTo(0, h - 90 + Math.sin(t * 0.5) * 8);
            p1.curveTo(w * 0.25, h - 120, w * 0.65, h - 70, w, h - 95);
            p1.lineTo(w, h);
            p1.closePath();
            g2.fill(p1);

            // Layer 2: Cheerful soft azure wave (#70CEF7)
            g2.setColor(new Color(0x70, 0xCE, 0xF7, 160));
            Path2D.Double p2 = new Path2D.Double();
            p2.moveTo(0, h);
            p2.lineTo(0, h - 60);
            p2.curveTo(w * 0.35, h - 95 + Math.cos(t * 0.6) * 6, w * 0.75, h - 45, w, h - 70);
            p2.lineTo(w, h);
            p2.closePath();
            g2.fill(p2);

            // Layer 3: Foreground bright blue wave (#93D9FA)
            g2.setColor(new Color(0x93, 0xD9, 0xFA, 180));
            Path2D.Double p3 = new Path2D.Double();
            p3.moveTo(0, h);
            p3.lineTo(0, h - 35);
            p3.curveTo(w * 0.45, h - 55, w * 0.85, h - 30, w, h - 45);
            p3.lineTo(w, h);
            p3.closePath();
            g2.fill(p3);

            // Subtle crest accent
            g2.setColor(new Color(0x02, 0x84, 0xC7, 90));
            g2.setStroke(new BasicStroke(1.5f));
            Path2D.Double c3 = new Path2D.Double();
            c3.moveTo(0, h - 35);
            c3.curveTo(w * 0.45, h - 55, w * 0.85, h - 30, w, h - 45);
            g2.draw(c3);
        }

        private void drawFloatingMarbles(Graphics2D g2, int w, int h, double t) {
            double[][] pos = {
                    {0.07, 0.22, 18, 0}, // Purple
                    {0.92, 0.24, 20, 1}, // Pink
                    {0.06, 0.58, 21, 2}, // Cyan
                    {0.93, 0.56, 19, 3}, // Green
                    {0.11, 0.82, 17, 4}, // Orange
                    {0.89, 0.80, 20, 5}  // Yellow
            };

            for (double[] p : pos) {
                int idx = (int) p[3];
                int mx = (int) (w * p[0] + Math.cos(t * 0.7 + idx * 1.4) * 8);
                int my = (int) (h * p[1] + Math.sin(t * 0.8 + idx * 1.2) * 10);
                int mr = (int) p[2];
                Color col = BG_MARBLE_COLORS[idx % BG_MARBLE_COLORS.length];

                // Soft drop shadow
                g2.setColor(new Color(0x0F, 0x17, 0x2A, 35));
                g2.fillOval(mx - mr + 2, my - mr + 4, mr * 2, mr * 2);

                Color hi = tint(col, 0.45f);
                Color sh = shade(col, 0.40f);
                RadialGradientPaint rg = new RadialGradientPaint(
                        new Point2D.Double(mx - mr * 0.32, my - mr * 0.35),
                        (float) (mr * 1.4),
                        new float[]{0f, 0.55f, 1f},
                        new Color[]{hi, col, sh}
                );
                g2.setPaint(rg);
                g2.fillOval(mx - mr, my - mr, mr * 2, mr * 2);

                // Glossy specular highlight
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillOval(mx - mr / 2, my - mr * 2 / 3, mr * 2 / 3, mr / 3);
            }
        }

        private void drawFloatingColorDots(Graphics2D g2, int w, int h, double t) {
            double[][] dots = {
                    {0.14, 0.14, 8, 0}, // Purple dot
                    {0.86, 0.16, 7, 1}, // Pink dot
                    {0.04, 0.40, 9, 2}, // Cyan dot
                    {0.96, 0.42, 8, 3}, // Green dot
                    {0.18, 0.68, 7, 4}, // Orange dot
                    {0.82, 0.70, 8, 5}  // Yellow dot
            };
            for (double[] d : dots) {
                int idx = (int) d[3];
                int dx = (int) (w * d[0] + Math.sin(t * 0.9 + idx) * 6);
                int dy = (int) (h * d[1] + Math.cos(t * 0.8 + idx) * 6);
                int r = (int) d[2];
                Color c = BG_MARBLE_COLORS[idx % BG_MARBLE_COLORS.length];

                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 160));
                g2.fillOval(dx - r, dy - r, r * 2, r * 2);
                g2.setColor(new Color(255, 255, 255, 180));
                g2.fillOval(dx - r / 2, dy - r / 2, r, r / 2);
            }
        }

        private void drawSparkles(Graphics2D g2, int w, int h, double t) {
            double[][] sPos = {
                    {0.18, 0.28, 0}, {0.80, 0.32, 1}, {0.24, 0.48, 1}, {0.76, 0.50, 0},
                    {0.12, 0.72, 0}, {0.88, 0.68, 1}, {0.28, 0.86, 1}, {0.72, 0.84, 0}
            };
            for (int i = 0; i < sPos.length; i++) {
                int sx = (int) (w * sPos[i][0]);
                int sy = (int) (h * sPos[i][1]);
                double pulse = (Math.sin(t * 2.4 + i * 1.1) + 1.0) / 2.0;
                int alpha = (int) (pulse * 180 + 60);
                int sz = (int) (4 + pulse * 5);

                // Alternating Saturated Gold and Purple star sparkles
                Color starCol = (sPos[i][2] == 0)
                        ? new Color(255, 210, 31, alpha)  // Saturated Gold/Yellow
                        : new Color(142, 68, 232, alpha); // Saturated Purple
                g2.setColor(starCol);
                Polygon star = new Polygon();
                star.addPoint(sx, sy - sz);
                star.addPoint(sx + sz / 3, sy - sz / 3);
                star.addPoint(sx + sz, sy);
                star.addPoint(sx + sz / 3, sy + sz / 3);
                star.addPoint(sx, sy + sz);
                star.addPoint(sx - sz / 3, sy + sz / 3);
                star.addPoint(sx - sz, sy);
                star.addPoint(sx - sz / 3, sy - sz / 3);
                g2.fillPolygon(star);
            }
        }
    }

    public static class TutorialDiagramPanel extends JPanel {
        private final int page;

        public TutorialDiagramPanel(int page) {
            this.page = page;
            setPreferredSize(new Dimension(420, 130));
            setMaximumSize(new Dimension(420, 130));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h / 2 - 10;

            switch (page) {
                case 0:
                    drawMoveDiagram(g2, cx, cy);
                    break;
                case 1:
                    drawJumpDiagram(g2, cx, cy);
                    break;
                case 2:
                    drawMultiJumpDiagram(g2, cx, cy);
                    break;
                case 3:
                    drawWinDiagram(g2, cx, cy);
                    break;
            }
            g2.dispose();
        }

        private void drawHoleCircle(Graphics2D g2, int x, int y, int r, Color fill, Color border) {
            g2.setColor(fill);
            g2.fillOval(x - r, y - r, r * 2, r * 2);
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval(x - r, y - r, r * 2, r * 2);
        }

        private void draw3DMarble(Graphics2D g2, int x, int y, int r, Color col) {
            Color hi = tint(col, 0.65f);
            Color sh = shade(col, 0.40f);
            RadialGradientPaint rg = new RadialGradientPaint(
                    new Point2D.Double(x - r * 0.35, y - r * 0.38),
                    (float) (r * 1.45),
                    new float[]{0f, 0.40f, 1f},
                    new Color[]{hi, col, sh}
            );
            g2.setPaint(rg);
            g2.fillOval(x - r, y - r, r * 2, r * 2);
            g2.setColor(new Color(255, 255, 255, 185));
            g2.fillOval(x - r / 2, y - r * 2 / 3, r * 2 / 3, r / 3);
        }

        private void drawMoveDiagram(Graphics2D g2, int cx, int cy) {
            int r = 13;
            int dist = 38;
            for (int i = 0; i < 6; i++) {
                double angle = Math.toRadians(i * 60);
                int nx = (int) (cx + dist * Math.cos(angle));
                int ny = (int) (cy + dist * Math.sin(angle));
                drawHoleCircle(g2, nx, ny, r, new Color(0xFA, 0xEE, 0xE7), CANDY_CYAN);

                g2.setColor(CANDY_CYAN);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cx, cy, nx, ny);
            }
            draw3DMarble(g2, cx, cy, r + 2, CANDY_YELLOW);

            g2.setColor(TEXT);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("1-Step Adjacent Move (Any of 6 directions)", cx - 120, cy + 58);
        }

        private void drawJumpDiagram(Graphics2D g2, int cx, int cy) {
            int r = 13;
            int step = 64;
            int x1 = cx - step;
            int x2 = cx;
            int x3 = cx + step;
            int y = cy + 6;

            drawHoleCircle(g2, x1, y, r, new Color(0xFA, 0xEE, 0xE7), new Color(0xDB, 0xCE, 0xD7));
            drawHoleCircle(g2, x2, y, r, new Color(0xFA, 0xEE, 0xE7), new Color(0xDB, 0xCE, 0xD7));
            drawHoleCircle(g2, x3, y, r, new Color(0xFA, 0xEE, 0xE7), CANDY_PURPLE);

            draw3DMarble(g2, x1, y, r, CANDY_YELLOW);
            draw3DMarble(g2, x2, y, r, CANDY_PURPLE);

            g2.setColor(CANDY_PURPLE);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            QuadCurve2D.Double arc = new QuadCurve2D.Double(x1, y - r, cx, y - 46, x3, y - r);
            g2.draw(arc);

            Polygon ah = new Polygon();
            ah.addPoint(x3, y - r);
            ah.addPoint(x3 - 8, y - r - 8);
            ah.addPoint(x3 - 2, y - r - 12);
            g2.fillPolygon(ah);

            g2.setColor(TEXT);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("Jump over 1 adjacent piece into the empty space directly beyond", cx - 170, cy + 50);
        }

        private void drawMultiJumpDiagram(Graphics2D g2, int cx, int cy) {
            int r = 12;
            int step = 46;
            int[] xs = {cx - step * 2, cx - step, cx, cx + step, cx + step * 2};
            int y = cy + 6;

            for (int i = 0; i < 5; i++) {
                drawHoleCircle(g2, xs[i], y, r, new Color(0xFA, 0xEE, 0xE7), new Color(0xDB, 0xCE, 0xD7));
            }

            draw3DMarble(g2, xs[0], y, r, CANDY_YELLOW);
            draw3DMarble(g2, xs[1], y, r, CANDY_PINK);
            draw3DMarble(g2, xs[3], y, r, CANDY_CYAN);

            g2.setColor(CANDY_PURPLE);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new QuadCurve2D.Double(xs[0], y - r, (xs[0] + xs[2]) / 2, y - 36, xs[2], y - r));
            g2.draw(new QuadCurve2D.Double(xs[2], y - r, (xs[2] + xs[4]) / 2, y - 36, xs[4], y - r));

            g2.setColor(CANDY_GREEN);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(xs[4] - r - 2, y - r - 2, (r + 2) * 2, (r + 2) * 2);

            g2.setColor(TEXT);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("Hop 1 ➔ Hop 2: Chain consecutive jumps across the board!", cx - 155, cy + 50);
        }

        private void drawWinDiagram(Graphics2D g2, int cx, int cy) {
            int r = 32;
            Polygon t1 = new Polygon();
            Polygon t2 = new Polygon();
            for (int i = 0; i < 3; i++) {
                double a1 = Math.toRadians(-90 + i * 120);
                double a2 = Math.toRadians(90 + i * 120);
                t1.addPoint((int) (cx + r * Math.cos(a1)), (int) (cy + r * Math.sin(a1)));
                t2.addPoint((int) (cx + r * Math.cos(a2)), (int) (cy + r * Math.sin(a2)));
            }
            g2.setColor(new Color(0xF0, 0xDD, 0xE8));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawPolygon(t1);
            g2.drawPolygon(t2);

            draw3DMarble(g2, cx, cy + (int) (r * 0.75), 8, CANDY_RED);

            g2.setColor(CANDY_GREEN);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(cx, cy + (int) (r * 0.4), cx, cy - (int) (r * 0.4));

            g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
            g2.drawString("🏆", cx - 11, cy - (int) (r * 0.6));

            g2.setColor(TEXT);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("First to move all 10 marbles into the opposite triangle wins!", cx - 155, cy + 54);
        }
    }

    public static class ConfettiOverlayPanel extends JPanel {
        private static class Particle {
            double x, y, vy, vx, rot, vrot;
            int size;
            Color color;
            boolean isCircle;
        }

        private final List<Particle> particles = new ArrayList<>();
        private Timer animTimer;

        public ConfettiOverlayPanel() {
            setOpaque(false);
            Color[] colors = {CANDY_RED, CANDY_ORANGE, CANDY_YELLOW, CANDY_GREEN, CANDY_CYAN, CANDY_PURPLE, CANDY_PINK};
            java.util.Random rnd = new java.util.Random();
            for (int i = 0; i < 40; i++) {
                Particle p = new Particle();
                p.x = rnd.nextInt(480);
                p.y = -rnd.nextInt(200);
                p.vx = rnd.nextDouble() * 2 - 1.0;
                p.vy = rnd.nextDouble() * 2.5 + 1.5;
                p.rot = rnd.nextDouble() * Math.PI;
                p.vrot = rnd.nextDouble() * 0.15 - 0.07;
                p.size = rnd.nextInt(6) + 6;
                p.color = colors[rnd.nextInt(colors.length)];
                p.isCircle = rnd.nextBoolean();
                particles.add(p);
            }

            animTimer = new Timer(33, e -> {
                int w = getWidth() > 0 ? getWidth() : 480;
                int h = getHeight() > 0 ? getHeight() : 420;
                for (Particle p : particles) {
                    p.y += p.vy;
                    p.x += p.vx;
                    p.rot += p.vrot;
                    if (p.y > h) {
                        p.y = -10;
                        p.x = rnd.nextInt(w);
                    }
                }
                repaint();
            });
            animTimer.start();
        }

        public void stop() {
            if (animTimer != null) animTimer.stop();
        }

        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            for (Particle p : particles) {
                Graphics2D gp = (Graphics2D) g2.create();
                gp.translate(p.x, p.y);
                gp.rotate(p.rot);
                gp.setColor(p.color);
                if (p.isCircle) {
                    gp.fillOval(-p.size / 2, -p.size / 2, p.size, p.size);
                } else {
                    gp.fillRect(-p.size / 2, -p.size / 3, p.size, p.size * 2 / 3);
                }
                gp.dispose();
            }
            g2.dispose();
        }
    }

    private static class StarLogoPanel extends JPanel {
        private final int size;

        public StarLogoPanel(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            double r = size * 0.40;

            // Subtle outer ambient candy glow (Purple & Pink)
            RadialGradientPaint glow = new RadialGradientPaint(
                    new Point2D.Double(cx, cy), (float) (r * 1.35),
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{new Color(142, 68, 232, 28), new Color(255, 95, 162, 16), new Color(255, 244, 232, 0)}
            );
            g2.setPaint(glow);
            g2.fillOval((int) (cx - r * 1.35), (int) (cy - r * 1.35), (int) (r * 2.7), (int) (r * 2.7));

            // Hexagram: two overlapping equilateral triangles
            Polygon t1 = new Polygon(); // Upward triangle
            Polygon t2 = new Polygon(); // Downward triangle

            for (int i = 0; i < 3; i++) {
                double angle1 = Math.toRadians(-90 + i * 120);
                double angle2 = Math.toRadians(90 + i * 120);
                t1.addPoint((int) (cx + r * Math.cos(angle1)), (int) (cy + r * Math.sin(angle1)));
                t2.addPoint((int) (cx + r * Math.cos(angle2)), (int) (cy + r * Math.sin(angle2)));
            }

            // Fill triangles with vibrant Candy Purple & Pink gradient
            GradientPaint hexGradient = new GradientPaint(
                    cx, (float) (cy - r), CANDY_PURPLE,
                    cx, (float) (cy + r), CANDY_PINK
            );
            g2.setPaint(hexGradient);
            g2.fillPolygon(t1);
            g2.fillPolygon(t2);

            // Crisp candy yellow outline
            g2.setColor(CANDY_YELLOW);
            g2.setStroke(new BasicStroke(2.4f));
            g2.drawPolygon(t1);
            g2.drawPolygon(t2);

            // Center jewel (White, Cyan, & Purple sparkle highlight)
            double innerR = r * 0.28;
            RadialGradientPaint jewel = new RadialGradientPaint(
                    new Point2D.Double(cx - innerR * 0.3, cy - innerR * 0.3), (float) (innerR * 1.2),
                    new float[]{0f, 0.5f, 1f},
                    new Color[]{new Color(255, 255, 255), CANDY_CYAN, CANDY_PURPLE}
            );
            g2.setPaint(jewel);
            g2.fillOval((int) (cx - innerR), (int) (cy - innerR), (int) (innerR * 2), (int) (innerR * 2));

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval((int) (cx - innerR), (int) (cy - innerR), (int) (innerR * 2), (int) (innerR * 2));

            g2.dispose();
        }
    }

    public static class ChineseCheckersCardPanel extends JPanel {
        private final int cornerRadius = 26;

        public ChineseCheckersCardPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // 1. Soft layered ambient shadow
            g2.setColor(new Color(45, 35, 64, 20));
            g2.fillRoundRect(5, 7, w - 10, h - 10, cornerRadius, cornerRadius);
            g2.setColor(new Color(45, 35, 64, 12));
            g2.fillRoundRect(2, 4, w - 4, h - 6, cornerRadius, cornerRadius);

            // 2. Card background (clean porcelain white with very soft warm gradient)
            GradientPaint bgGradient = new GradientPaint(
                    0, 0, new Color(0xFFFFFF),
                    0, h, new Color(0xFFFBF8)
            );
            g2.setPaint(bgGradient);
            g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

            // 3. Subtle Chinese Checkers triangle geometric accents in card corners
            g2.setColor(new Color(142, 68, 232, 16));
            Polygon triTL = new Polygon(new int[]{14, 40, 14}, new int[]{14, 14, 40}, 3);
            g2.fillPolygon(triTL);
            Polygon triTR = new Polygon(new int[]{w - 14, w - 40, w - 14}, new int[]{14, 14, 40}, 3);
            g2.fillPolygon(triTR);
            Polygon triBL = new Polygon(new int[]{14, 40, 14}, new int[]{h - 14, h - 14, h - 40}, 3);
            g2.fillPolygon(triBL);
            Polygon triBR = new Polygon(new int[]{w - 14, w - 40, w - 14}, new int[]{h - 14, h - 14, h - 40}, 3);
            g2.fillPolygon(triBR);

            // 4. Double border: Outer candy border + inner delicate purple border
            g2.setStroke(new BasicStroke(2.2f));
            g2.setColor(new Color(0xE8D5E5));
            g2.drawRoundRect(1, 1, w - 3, h - 3, cornerRadius, cornerRadius);

            g2.setStroke(new BasicStroke(1.0f));
            g2.setColor(new Color(142, 68, 232, 35));
            g2.drawRoundRect(4, 4, w - 9, h - 9, cornerRadius - 4, cornerRadius - 4);

            g2.dispose();
        }
    }

    public static class DecorativeMarblesBar extends JPanel {
        private static final Color[] MARBLE_COLORS = {
                CANDY_RED, CANDY_ORANGE, CANDY_YELLOW, CANDY_GREEN, CANDY_CYAN, CANDY_PURPLE
        };

        public DecorativeMarblesBar() {
            setPreferredSize(new Dimension(170, 20));
            setMaximumSize(new Dimension(170, 20));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int marbleCount = MARBLE_COLORS.length;
            int diameter = 13;
            int spacing = 11;
            int totalW = marbleCount * diameter + (marbleCount - 1) * spacing;
            int startX = (getWidth() - totalW) / 2;
            int y = (getHeight() - diameter) / 2;

            for (int i = 0; i < marbleCount; i++) {
                int x = startX + i * (diameter + spacing);
                Color base = MARBLE_COLORS[i];

                // Marble shadow
                g2.setColor(new Color(0, 0, 0, 30));
                g2.fillOval(x, y + 1, diameter, diameter);

                // 3D marble radial gradient
                RadialGradientPaint rgp = new RadialGradientPaint(
                        new Point2D.Double(x + diameter * 0.35, y + diameter * 0.35),
                        (float) (diameter * 0.65),
                        new float[]{0f, 0.6f, 1f},
                        new Color[]{tint(base, 0.45f), base, shade(base, 0.65f)}
                );
                g2.setPaint(rgp);
                g2.fillOval(x, y, diameter, diameter);

                // Specular highlight
                g2.setColor(new Color(255, 255, 255, 190));
                g2.fillOval(x + diameter / 4, y + diameter / 5, diameter / 3, diameter / 4);
            }
            g2.dispose();
        }
    }

    public static class ThemedInputField extends JPanel {
        private boolean isFocused = false;

        public ThemedInputField(String iconEmoji, JTextField textField) {
            setLayout(new BorderLayout(8, 0));
            setOpaque(false);
            setPreferredSize(new Dimension(330, 44));
            setMaximumSize(new Dimension(340, 44));
            setMinimumSize(new Dimension(260, 40));

            // Icon on left
            JLabel iconLabel = new JLabel(iconEmoji, SwingConstants.CENTER);
            iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            iconLabel.setPreferredSize(new Dimension(36, 36));
            iconLabel.setForeground(CANDY_PURPLE);
            add(iconLabel, BorderLayout.WEST);

            // Text field inside
            textField.setFont(new Font("SansSerif", Font.PLAIN, 14));
            textField.setForeground(TEXT);
            textField.setCaretColor(CANDY_PURPLE);
            textField.setOpaque(false);
            textField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));

            textField.addFocusListener(new FocusListener() {
                @Override
                public void focusGained(FocusEvent e) {
                    isFocused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    isFocused = false;
                    repaint();
                }
            });

            add(textField, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = 16;

            // Rounded background
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);

            // Focus glow or subtle border
            if (isFocused) {
                g2.setColor(CANDY_PURPLE);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            } else {
                g2.setColor(new Color(0xE0D4E5));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            }

            g2.dispose();
        }
    }

    /**
     * Circular 3D spherical ball avatar matching player's piece color.
     */
    private static class PlayerAvatarBall extends JPanel {
        private final Color color;
        private final String text;

        public PlayerAvatarBall(Color color, String text) {
            this.color = color;
            this.text = text;
            setPreferredSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int r = Math.min(w, h) / 2 - 2;
            int cx = w / 2;
            int cy = h / 2;

            // Soft shadow for light surfaces
            g2.setColor(new Color(0, 0, 0, 45));
            g2.fillOval(cx - r + 1, cy - r + 2, r * 2, r * 2);

            // 3D Spherical body
            Color highlight = tint(color, 0.65f);
            Color shade = shade(color, 0.40f);
            RadialGradientPaint sphereGrad = new RadialGradientPaint(
                    new Point2D.Double(cx - r * 0.35, cy - r * 0.38),
                    (float) (r * 1.45),
                    new float[]{0f, 0.40f, 1f},
                    new Color[]{highlight, color, shade}
            );
            g2.setPaint(sphereGrad);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            // Colored border
            g2.setColor(new Color(255, 255, 255, 80));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            // Specular gloss reflection
            g2.setColor(new Color(255, 255, 255, 185));
            g2.fillOval(cx - r / 2, cy - r * 2 / 3, r * 2 / 3, r / 3);

            // Initials inside
            if (text != null && !text.isBlank()) {
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int tx = cx - fm.stringWidth(text) / 2;
                int ty = cy + fm.getAscent() / 2 - 2;
                g2.drawString(text, tx, ty);
            }

            g2.dispose();
        }
    }

    /**
     * Compact rectangular player card for one of the 6 outer star positions:
     * - Circular 3D ball avatar matching piece color
     * - Player Name & ID
     * - Player Color
     * - Current Status (YOUR TURN, WAITING, ACTIVE TURN)
     * - Live countdown timer (visible ONLY when active!)
     */
    private static class PlayerCardPanel extends JPanel {
        final String playerName;
        final String playerId;
        final Color playerColor;
        final String colorName;
        final String initials;
        final boolean isLocalHuman;

        final JLabel nameLabel = new JLabel();
        final JLabel idLabel = new JLabel();
        final JLabel statusLabel = new JLabel();
        final JLabel timerLabel = new JLabel();
        final PlayerAvatarBall avatarBall;

        public PlayerCardPanel(String playerName, String playerId, Color playerColor, String colorName, String initials, boolean isLocalHuman) {
            this.playerName = playerName;
            this.playerId = playerId;
            this.playerColor = playerColor;
            this.colorName = colorName;
            this.initials = initials;
            this.isLocalHuman = isLocalHuman;

            setLayout(new BorderLayout(8, 0));
            setPreferredSize(new Dimension(195, 66));
            setMaximumSize(new Dimension(195, 66));
            setMinimumSize(new Dimension(180, 60));
            setBackground(PANEL);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(PANEL_BORDER, 1),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)
            ));

            avatarBall = new PlayerAvatarBall(playerColor, initials);
            add(avatarBall, BorderLayout.WEST);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

            String badge = isLocalHuman ? " (You)" : ("AI".equals(playerName) ? " (AI)" : "");
            nameLabel.setText(playerName + badge);
            nameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            nameLabel.setForeground(TEXT);

            idLabel.setText("Player ID: " + playerId + " • " + colorName);
            idLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
            idLabel.setForeground(MUTED);

            JPanel bottomRow = new JPanel(new BorderLayout());
            bottomRow.setOpaque(false);

            statusLabel.setText("WAITING");
            statusLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
            statusLabel.setForeground(MUTED);

            timerLabel.setText("");
            timerLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
            timerLabel.setForeground(SUCCESS);

            bottomRow.add(statusLabel, BorderLayout.WEST);
            bottomRow.add(timerLabel, BorderLayout.EAST);

            info.add(nameLabel);
            info.add(Box.createVerticalStrut(2));
            info.add(idLabel);
            info.add(Box.createVerticalStrut(2));
            info.add(bottomRow);

            add(info, BorderLayout.CENTER);
        }

        public void setActive(boolean active, int seconds, String customStatus) {
            if (active) {
                setBackground(new Color(0xFFFDF0)); // Subtle warm highlight
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(CANDY_PURPLE, 2),
                        BorderFactory.createEmptyBorder(5, 7, 5, 7)
                ));
                nameLabel.setForeground(TEXT);
                if (customStatus != null) {
                    statusLabel.setText(customStatus);
                    statusLabel.setForeground(CANDY_PINK);
                } else {
                    statusLabel.setText(isLocalHuman ? "● YOUR TURN" : "● ACTIVE TURN");
                    statusLabel.setForeground(isLocalHuman ? CANDY_GREEN : CANDY_PURPLE);
                }

                if (seconds > 0) {
                    timerLabel.setText(String.format("%02ds", seconds));
                    if (seconds <= 5) {
                        timerLabel.setForeground(CANDY_RED);
                    } else if (seconds <= 10) {
                        timerLabel.setForeground(CANDY_ORANGE);
                    } else {
                        timerLabel.setForeground(CANDY_GREEN);
                    }
                } else {
                    timerLabel.setText("00s");
                    timerLabel.setForeground(CANDY_RED);
                }
            } else {
                setBackground(PANEL);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(PANEL_BORDER, 1),
                        BorderFactory.createEmptyBorder(6, 8, 6, 8)
                ));
                nameLabel.setForeground(TEXT);
                statusLabel.setText(customStatus != null ? customStatus : "WAITING");
                statusLabel.setForeground(MUTED);
                timerLabel.setText(""); // Timer hidden for waiting player!
            }
            revalidate();
            repaint();
        }
    }

    /**
     * Subtle placeholder card for unused/empty player slots around the board.
     */
    private static class EmptySlotCardPanel extends JPanel {
        public EmptySlotCardPanel(String slotName) {
            setLayout(new GridBagLayout());
            setPreferredSize(new Dimension(195, 46));
            setMaximumSize(new Dimension(195, 46));
            setMinimumSize(new Dimension(180, 40));
            setBackground(BG_ALT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createDashedBorder(PANEL_BORDER, 2, 3, 2, true),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)
            ));

            JPanel box = new JPanel();
            box.setOpaque(false);
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

            JLabel title = new JLabel("Empty Slot");
            title.setFont(new Font("SansSerif", Font.BOLD, 11));
            title.setForeground(new Color(0x94A3B8));
            title.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel sub = new JLabel(slotName != null ? slotName : "Waiting...");
            sub.setFont(new Font("SansSerif", Font.ITALIC, 10));
            sub.setForeground(new Color(0xCBD5E1));
            sub.setAlignmentX(Component.CENTER_ALIGNMENT);

            box.add(title);
            box.add(Box.createVerticalStrut(2));
            box.add(sub);

            add(box);
        }
    }

    private static Color tint(Color c, float factor) {
        int r = (int) (c.getRed() + (255 - c.getRed()) * factor);
        int g = (int) (c.getGreen() + (255 - c.getGreen()) * factor);
        int b = (int) (c.getBlue() + (255 - c.getBlue()) * factor);
        return new Color(Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }

    private static Color shade(Color c, float factor) {
        int r = (int) (c.getRed() * factor);
        int g = (int) (c.getGreen() * factor);
        int b = (int) (c.getBlue() * factor);
        return new Color(Math.max(0, r), Math.max(0, g), Math.max(0, b));
    }

    private String getPlayerInitials(String name) {
        if (name == null || name.isBlank()) return "P";
        if ("AI".equalsIgnoreCase(name) || name.contains("AI")) return "AI";
        String[] parts = name.trim().split("[ _]+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        if (name.length() >= 2) {
            return name.substring(0, 2).toUpperCase();
        }
        return name.toUpperCase();
    }

    /**
     * Maps players to their respective 6 outer star positions matching starting corner triangles.
     */
    private void updateSixPlayerSlots(List<String> players, String activePlayer) {
        if (players == null || players.isEmpty()) return;

        int[] assignedCorners = CORNERS_BY_PLAYER_COUNT.getOrDefault(players.size(), new int[]{0, 3});
        String localHuman = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        // Map cornerIndex -> playerIndex
        Map<Integer, Integer> cornerToPlayer = new HashMap<>();
        for (int i = 0; i < players.size() && i < assignedCorners.length; i++) {
            cornerToPlayer.put(assignedCorners[i], i);
        }

        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            slotPanel.removeAll();

            if (cornerToPlayer.containsKey(slot)) {
                int pIdx = cornerToPlayer.get(slot);
                String pName = players.get(pIdx);
                Color col = BoardPanel.PALETTE[pIdx % BoardPanel.PALETTE.length];
                String cName = COLOR_NAMES[pIdx % COLOR_NAMES.length];
                String pId = (isAiMode && "AI".equals(pName)) ? "AI-001" : String.format("P%03d", pIdx + 1);
                String initials = getPlayerInitials(pName);
                boolean isLocal = pName.equals(localHuman);

                PlayerCardPanel card = new PlayerCardPanel(pName, pId, col, cName, initials, isLocal);
                boolean isActive = pName.equals(activePlayer);
                String customStatus = null;
                if (isAiMode && "AI".equals(pName) && isAiThinking) {
                    customStatus = "Thinking...";
                }
                card.setActive(isActive, turnSecondsRemaining, customStatus);
                slotPanel.add(card);
            } else {
                EmptySlotCardPanel emptyCard = new EmptySlotCardPanel(SLOT_NAMES[slot]);
                slotPanel.add(emptyCard);
            }

            slotPanel.revalidate();
            slotPanel.repaint();
        }
    }

    private void updatePlayerCardHighlight(String activePlayer) {
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                boolean isActive = card.playerName.equals(activePlayer);
                String customStatus = null;
                if (isAiMode && "AI".equals(card.playerName) && isAiThinking) {
                    customStatus = "Thinking...";
                }
                card.setActive(isActive, turnSecondsRemaining, customStatus);
            }
        }
    }

    private void updateAiThinkingStatus(String statusText) {
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                if ("AI".equals(card.playerName)) {
                    card.statusLabel.setText("🤖 " + statusText);
                }
            }
        }
    }

    private static JButton createGameButton(String text, Color baseColor, Color hoverColor, int width, int height) {
        boolean isBright = baseColor.equals(CANDY_YELLOW)
                || baseColor.equals(YELLOW_HOVER)
                || baseColor.equals(SECONDARY_BTN)
                || baseColor.equals(SECONDARY_BTN_HOVER)
                || (baseColor.getRed() * 0.299 + baseColor.getGreen() * 0.587 + baseColor.getBlue() * 0.114 > 170);

        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pressed = getModel().isPressed();
                boolean hover = getModel().isRollover();

                int w = getWidth();
                int h = getHeight();

                // Soft playful drop shadow
                g2.setColor(new Color(0x74, 0x6B, 0x80, hover ? 35 : 22));
                g2.fillRoundRect(0, 3, w, h - 3, 14, 14);

                Color fill = pressed ? baseColor.darker() : (hover ? hoverColor : baseColor);
                g2.setColor(fill);
                int btnH = pressed ? h : h - 2;
                g2.fillRoundRect(0, pressed ? 2 : 0, w, btnH, 14, 14);

                if (isBright) {
                    // Border for secondary / light button
                    g2.setColor(PANEL_BORDER);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, pressed ? 2 : 0, w - 1, btnH - 1, 14, 14);
                } else {
                    // Subtle top gloss sheen for candy effect
                    g2.setColor(new Color(255, 255, 255, hover ? 65 : 45));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(1, pressed ? 3 : 1, w - 3, (btnH - 2) / 2, 12, 12);
                }

                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(BUTTON_FONT);
        btn.setForeground(isBright ? TEXT : Color.WHITE);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setMaximumSize(new Dimension(width, height));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        return btn;
    }

    // ------------------------------------------------------------------
    // 1. SPLASH SCREEN
    // ------------------------------------------------------------------

    private JPanel buildSplashPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        StarLogoPanel logo = new StarLogoPanel(120);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(logo);

        content.add(Box.createVerticalStrut(20));

        JLabel title = new JLabel("CHINESE CHECKERS");
        title.setFont(HERO_FONT);
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(6));

        JLabel subtitle = new JLabel("Deluxe Edition • Multiplayer & AI");
        subtitle.setFont(SECTION_FONT);
        subtitle.setForeground(CANDY_PINK);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(subtitle);

        content.add(Box.createVerticalStrut(36));

        JProgressBar progress = new JProgressBar(0, 100);
        progress.setPreferredSize(new Dimension(280, 10));
        progress.setMaximumSize(new Dimension(280, 10));
        progress.setForeground(CANDY_PURPLE);
        progress.setBackground(Color.WHITE);
        progress.setBorderPainted(false);
        progress.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(progress);

        content.add(Box.createVerticalStrut(10));

        JLabel loadingText = new JLabel("Loading game assets...");
        loadingText.setFont(new Font("SansSerif", Font.PLAIN, 12));
        loadingText.setForeground(MUTED);
        loadingText.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(loadingText);

        root.add(content);

        // Smooth animated splash loader (1.6 seconds total)
        Timer splashTimer = new Timer(30, null);
        final int[] progressVal = {0};
        splashTimer.addActionListener(e -> {
            progressVal[0] += 2;
            progress.setValue(progressVal[0]);
            if (progressVal[0] == 40) {
                loadingText.setText("Initializing board geometry...");
            } else if (progressVal[0] == 80) {
                loadingText.setText("Ready!");
            } else if (progressVal[0] >= 100) {
                splashTimer.stop();
                cardLayout.show(cards, MAIN_MENU);
                testServerConnectionSilently();
            }
        });
        splashTimer.start();

        return root;
    }

    private void testServerConnectionSilently() {
        if (client != null && client.isConnected()) {
            updateHomeServerStatus(true);
            return;
        }
        connectSocketAsync(lastHost, lastPort, () -> {
            updateHomeServerStatus(true);
            updateSettingsStatus();
        }, error -> {
            updateHomeServerStatus(false);
            updateSettingsStatus();
        });
    }

    private void updateHomeServerStatus(boolean online) {
        if (homeServerStatusBadge != null) {
            homeServerStatusBadge.setText(online ? "● ONLINE" : "● OFFLINE");
            homeServerStatusBadge.setForeground(online ? CANDY_GREEN : MUTED);
        }
    }

    private void updateHomeAccountHeader() {
        if (homeAccountPanel == null) return;
        homeAccountPanel.removeAll();
        if (myUsername != null && !myUsername.isBlank()) {
            homeAccountPanel.add(new UserAvatarIcon(myUsername, 26));
            JLabel userLbl = new JLabel("@" + myUsername);
            userLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
            userLbl.setForeground(TEXT);
            homeAccountPanel.add(userLbl);

            JButton logoutBtn = createGameButton("LOG OUT", CANDY_RED, RED_HOVER, 90, 32);
            logoutBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
            logoutBtn.addActionListener(e -> handleLogoutAction());
            homeAccountPanel.add(logoutBtn);
        } else {
            JButton loginBtn = createGameButton("👤 LOGIN", CANDY_GREEN, GREEN_HOVER, 100, 34);
            loginBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            loginBtn.addActionListener(e -> {
                authReturnScreen = MAIN_MENU;
                cardLayout.show(cards, LOGIN);
            });

            JButton regBtn = createGameButton("📝 REGISTER", CANDY_PINK, PINK_HOVER, 110, 34);
            regBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            regBtn.addActionListener(e -> {
                authReturnScreen = MAIN_MENU;
                cardLayout.show(cards, REGISTER);
            });

            homeAccountPanel.add(loginBtn);
            homeAccountPanel.add(regBtn);
        }
        homeAccountPanel.revalidate();
        homeAccountPanel.repaint();
    }

    // ------------------------------------------------------------------
    // 2. MAIN MENU SCREEN (STUNNING CANDY HOME SCREEN)
    // ------------------------------------------------------------------

    private JPanel buildMainMenuPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel();
        root.setLayout(new BorderLayout(12, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 20, 10, 20));

        // 1. TOP BAR: Server Status (Left) + Account Section (Right)
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JPanel leftStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        leftStatus.setOpaque(false);
        homeServerStatusBadge.setFont(new Font("SansSerif", Font.BOLD, 13));
        homeServerStatusBadge.setForeground(MUTED);
        homeServerStatusBadge.setCursor(new Cursor(Cursor.HAND_CURSOR));
        homeServerStatusBadge.setToolTipText("Server: " + lastHost + ":" + lastPort + " (Click to configure)");
        homeServerStatusBadge.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showSettingsDialog();
            }
        });
        leftStatus.add(homeServerStatusBadge);
        topBar.add(leftStatus, BorderLayout.WEST);

        homeAccountPanel.setOpaque(false);
        updateHomeAccountHeader();
        topBar.add(homeAccountPanel, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // 2. CENTER CONTENT: Logo -> Center Star Board -> PLAY NOW -> Secondary Buttons
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        CandyTitleLogo logo = new CandyTitleLogo();
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(logo);

        center.add(Box.createVerticalStrut(4));

        HomeCenterStarBoard centerBoard = new HomeCenterStarBoard(360, 250);
        centerBoard.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(centerBoard);

        center.add(Box.createVerticalStrut(14));

        // PRIMARY BUTTON: PLAY NOW
        CandyPillButton playNowBtn = new CandyPillButton("▶   PLAY NOW", CANDY_PURPLE, CANDY_PINK, 310, 52);
        playNowBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        playNowBtn.addActionListener(e -> cardLayout.show(cards, PLAY_MENU));
        center.add(playNowBtn);

        center.add(Box.createVerticalStrut(12));

        // SECONDARY BUTTONS ROW
        JPanel secRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        secRow.setOpaque(false);

        JButton multiBtn = createGameButton("👥   MULTIPLAYER", CANDY_CYAN, CYAN_HOVER, 175, 42);
        multiBtn.addActionListener(e -> navigateToMultiplayer(null));

        JButton aiBtn = createGameButton("🤖   PLAY WITH AI", CANDY_GREEN, GREEN_HOVER, 175, 42);
        aiBtn.addActionListener(e -> cardLayout.show(cards, AI_DIFFICULTY));

        JButton rulesBtn = createGameButton("📖   HOW TO PLAY", CANDY_YELLOW, YELLOW_HOVER, 175, 42);
        rulesBtn.addActionListener(e -> showHowToPlayDialog());

        secRow.add(multiBtn);
        secRow.add(aiBtn);
        secRow.add(rulesBtn);

        center.add(secRow);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.add(center);
        root.add(centerWrapper, BorderLayout.CENTER);

        // 3. BOTTOM BAR: Subtle Footer + Circular Settings Gear
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        JLabel footerBrand = new JLabel("Chinese Checkers • Deluxe Edition");
        footerBrand.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footerBrand.setForeground(MUTED);
        footerBrand.setHorizontalAlignment(SwingConstants.CENTER);
        bottomBar.add(footerBrand, BorderLayout.CENTER);

        JPanel gearWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        gearWrapper.setOpaque(false);
        gearWrapper.add(new CircularGearButton(42, this::showSettingsDialog));
        bottomBar.add(gearWrapper, BorderLayout.EAST);

        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    private void navigateToMultiplayer(String initialAction) {
        connectReturnScreen = MAIN_MENU;
        if (client == null || !client.isConnected()) {
            connectSocketAsync(lastHost, lastPort, () -> {
                updateHomeServerStatus(true);
                updateSettingsStatus();
                if (sessionId == null) {
                    authReturnScreen = LOBBY;
                    cardLayout.show(cards, LOGIN);
                } else {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    cardLayout.show(cards, LOBBY);
                }
            }, error -> {
                updateHomeServerStatus(false);
                authReturnScreen = LOBBY;
                cardLayout.show(cards, LOGIN);
            });
        } else if (sessionId == null) {
            authReturnScreen = LOBBY;
            cardLayout.show(cards, LOGIN);
        } else {
            client.send("LIST_ROOMS");
            client.send("LOBBY");
            cardLayout.show(cards, LOBBY);
            if ("CREATE".equals(initialAction)) {
                createRoomNameField.requestFocusInWindow();
            } else if ("JOIN".equals(initialAction)) {
                joinRoomField.requestFocusInWindow();
            }
        }
    }

    private void showHowToPlayDialog() {
        JDialog dialog = new JDialog(this, "How to Play Chinese Checkers", true);
        dialog.setLayout(new BorderLayout());

        JPanel card = cardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titleLbl = new JLabel("HOW TO PLAY CHINESE CHECKERS");
        titleLbl.setFont(TITLE_FONT);
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(6));

        final int[] currentPage = {0};
        String[] stepBadges = {
                "STEP 1 OF 4: ADJACENT HOP",
                "STEP 2 OF 4: SINGLE JUMP",
                "STEP 3 OF 4: MULTIPLE JUMP CHAINS",
                "STEP 4 OF 4: WINNING THE GAME"
        };
        String[] stepDescriptions = {
                "<html><div style='text-align: center; width: 380px; font-family: sans-serif; font-size: 12px; color: #2D2340; line-height: 1.4;'>"
                        + "Select any of your marbles and move it <b>1 step</b> into an adjacent empty hole in any of the 6 directions."
                        + "</div></html>",
                "<html><div style='text-align: center; width: 380px; font-family: sans-serif; font-size: 12px; color: #2D2340; line-height: 1.4;'>"
                        + "Jump over any adjacent marble (friendly or opponent) into the <b>empty space directly beyond it</b> along the same line."
                        + "</div></html>",
                "<html><div style='text-align: center; width: 380px; font-family: sans-serif; font-size: 12px; color: #2D2340; line-height: 1.4;'>"
                        + "If another jump is open after landing, continue hopping! A series of jumps lets you traverse across the entire board in a single turn."
                        + "</div></html>",
                "<html><div style='text-align: center; width: 380px; font-family: sans-serif; font-size: 12px; color: #2D2340; line-height: 1.4;'>"
                        + "Race all <b>10 of your colored marbles</b> into the opposite triangle point. The first player to completely occupy the opposite point wins the game!"
                        + "</div></html>"
        };

        JLabel badgeLbl = new JLabel(stepBadges[0]);
        badgeLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        badgeLbl.setForeground(CANDY_ORANGE);
        badgeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(badgeLbl);

        card.add(Box.createVerticalStrut(10));

        JPanel diagramContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        diagramContainer.setOpaque(false);
        diagramContainer.add(new TutorialDiagramPanel(0));
        card.add(diagramContainer);

        card.add(Box.createVerticalStrut(10));

        JLabel descLbl = new JLabel(stepDescriptions[0]);
        descLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(descLbl);

        card.add(Box.createVerticalStrut(14));

        JLabel dotsLbl = new JLabel("●   ○   ○   ○");
        dotsLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        dotsLbl.setForeground(CANDY_PURPLE);
        dotsLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(dotsLbl);

        card.add(Box.createVerticalStrut(16));

        JPanel navRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        navRow.setOpaque(false);

        JButton prevBtn = createGameButton("← PREVIOUS", SECONDARY_BTN, SECONDARY_BTN_HOVER, 130, 38);
        prevBtn.setEnabled(false);

        JButton nextBtn = createGameButton("NEXT →", CANDY_GREEN, GREEN_HOVER, 130, 38);

        Runnable updatePage = () -> {
            badgeLbl.setText(stepBadges[currentPage[0]]);
            descLbl.setText(stepDescriptions[currentPage[0]]);
            diagramContainer.removeAll();
            diagramContainer.add(new TutorialDiagramPanel(currentPage[0]));
            diagramContainer.revalidate();
            diagramContainer.repaint();

            String[] dots = {"●   ○   ○   ○", "○   ●   ○   ○", "○   ○   ●   ○", "○   ○   ○   ●"};
            dotsLbl.setText(dots[currentPage[0]]);

            prevBtn.setEnabled(currentPage[0] > 0);
            nextBtn.setText(currentPage[0] == 3 ? "GOT IT!" : "NEXT →");
            card.revalidate();
            card.repaint();
        };

        prevBtn.addActionListener(e -> {
            if (currentPage[0] > 0) {
                currentPage[0]--;
                updatePage.run();
            }
        });

        nextBtn.addActionListener(e -> {
            if (currentPage[0] < 3) {
                currentPage[0]++;
                updatePage.run();
            } else {
                dialog.dispose();
            }
        });

        navRow.add(prevBtn);
        navRow.add(nextBtn);
        card.add(navRow);

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.add(card);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ------------------------------------------------------------------
    // 3. PLAY MENU SCREEN
    // ------------------------------------------------------------------

    private JPanel buildPlayMenuPanel() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("SELECT GAME MODE");
        title.setFont(TITLE_FONT);
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(6));

        JLabel sub = new JLabel("Challenge our intelligent AI or play with friends online");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(sub);

        content.add(Box.createVerticalStrut(32));

        // 🤖 PLAY WITH AI
        JButton aiButton = createGameButton("🤖   PLAY WITH AI", PRIMARY_BTN, PRIMARY_BTN_HOVER, 280, 52);
        aiButton.addActionListener(e -> cardLayout.show(cards, AI_DIFFICULTY));
        content.add(aiButton);

        content.add(Box.createVerticalStrut(14));

        // 👥 PLAY WITH FRIENDS
        JButton friendsButton = createGameButton("👥   PLAY WITH FRIENDS", CANDY_CYAN, CYAN_HOVER, 280, 52);
        friendsButton.addActionListener(e -> navigateToMultiplayer(null));
        content.add(friendsButton);

        content.add(Box.createVerticalStrut(22));

        // ← BACK
        JButton backButton = createGameButton("←   BACK TO MAIN MENU", SECONDARY_BTN, SECONDARY_BTN_HOVER, 280, 44);
        backButton.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
        content.add(backButton);

        root.add(content);
        return wrapWithGear(root);
    }

    // ------------------------------------------------------------------
    // 4. AI DIFFICULTY SCREEN
    // ------------------------------------------------------------------

    private JPanel buildAiDifficultyPanel() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("SELECT AI DIFFICULTY");
        title.setFont(TITLE_FONT);
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(6));

        JLabel sub = new JLabel("Choose your preferred challenge level");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(sub);

        content.add(Box.createVerticalStrut(24));

        // 🟢 EASY
        JButton easyBtn = createGameButton("🟢   EASY", EASY_COLOR, EASY_HOVER, 280, 46);
        easyBtn.addActionListener(e -> selectDifficulty("EASY"));
        content.add(easyBtn);

        content.add(Box.createVerticalStrut(10));

        // 🟡 MEDIUM
        JButton mediumBtn = createGameButton("🟡   MEDIUM", MEDIUM_COLOR, MEDIUM_HOVER, 280, 46);
        mediumBtn.addActionListener(e -> selectDifficulty("MEDIUM"));
        content.add(mediumBtn);

        content.add(Box.createVerticalStrut(10));

        // 🔴 HARD
        JButton hardBtn = createGameButton("🔴   HARD", HARD_COLOR, HARD_HOVER, 280, 46);
        hardBtn.addActionListener(e -> selectDifficulty("HARD"));
        content.add(hardBtn);

        content.add(Box.createVerticalStrut(18));

        aiDifficultySelectionLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        aiDifficultySelectionLabel.setForeground(CANDY_PURPLE);
        aiDifficultySelectionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(aiDifficultySelectionLabel);

        content.add(Box.createVerticalStrut(20));

        // ▶ START GAME
        JButton startBtn = createGameButton("▶   START GAME", PRIMARY_BTN, PRIMARY_BTN_HOVER, 280, 48);
        startBtn.addActionListener(e -> onStartAiGameClicked());
        content.add(startBtn);

        content.add(Box.createVerticalStrut(10));

        // ← BACK
        JButton backBtn = createGameButton("←   BACK", SECONDARY_BTN, SECONDARY_BTN_HOVER, 280, 42);
        backBtn.addActionListener(e -> cardLayout.show(cards, PLAY_MENU));
        content.add(backBtn);

        root.add(content);
        return wrapWithGear(root);
    }

    private void selectDifficulty(String diff) {
        this.selectedDifficulty = diff;
        aiDifficultySelectionLabel.setText("Selected Difficulty: " + diff);
    }

    private void onStartAiGameClicked() {
        startAiGame(selectedDifficulty);
    }

    // ------------------------------------------------------------------
    // AI GAME ENGINE & 30-SECOND TURN TIMER INTEGRATION
    // ------------------------------------------------------------------

    private void startAiGame(String difficulty) {
        cleanupActiveGame();

        isAiMode = true;
        aiDifficulty = difficulty;
        String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        aiGame = new ChineseCheckersGame(Arrays.asList(player, "AI"));
        aiGame.startGame();

        isGameActive = true;
        gameStartTimeMillis = System.currentTimeMillis();

        boardPanel.clearLastMove();
        boardPanel.setInteractive(true);
        boardPanel.setPlayers(Arrays.asList(player, "AI"));
        boardPanel.setMyUsername(player);
        boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), player);

        hudBadgeLabel.setText("[AI MODE • " + getDifficultyBadgeText(difficulty) + "]");

        totalMovesInGame = 0;
        updateEastTimerDisplay();

        updateSixPlayerSlots(Arrays.asList(player, "AI"), player);
        updateTurnHud(player);

        startTotalGameTimer();
        resetAndStartTurnTimer(player);

        cardLayout.show(cards, GAME);
        setStatus("AI match started on " + difficulty + " difficulty.");
    }

    private String getDifficultyBadgeText(String difficulty) {
        switch (difficulty) {
            case "EASY":
                return "🟢 EASY";
            case "HARD":
                return "🔴 HARD";
            default:
                return "🟡 MEDIUM";
        }
    }

    private void startTotalGameTimer() {
        if (totalGameTimer != null) {
            totalGameTimer.stop();
        }
        totalGameTimer = new Timer(1000, e -> {
            if (isGameActive && gameStartTimeMillis > 0) {
                long elapsedSec = (System.currentTimeMillis() - gameStartTimeMillis) / 1000;
                gameTimeLabel.setText(String.format("MATCH TIME %02d:%02d", elapsedSec / 60, elapsedSec % 60));
            }
        });
        totalGameTimer.setInitialDelay(1000);
        totalGameTimer.start();
    }

    private void resetAndStartTurnTimer(String activePlayer) {
        stopTurnTimer();

        if (!isGameActive) {
            return;
        }

        currentActivePlayerName = activePlayer;
        turnSecondsRemaining = TURN_TIME_LIMIT_SECONDS;
        updateTimerDisplay();

        turnCountdownTimer = new Timer(1000, e -> {
            if (!isGameActive) {
                stopTurnTimer();
                return;
            }

            turnSecondsRemaining--;
            updateTimerDisplay();

            if (turnSecondsRemaining <= 0) {
                stopTurnTimer();
                handleTurnTimeout(currentActivePlayerName);
            }
        });
        turnCountdownTimer.setInitialDelay(1000);
        turnCountdownTimer.start();
    }

    private void stopTurnTimer() {
        if (turnCountdownTimer != null) {
            turnCountdownTimer.stop();
            turnCountdownTimer = null;
        }
    }

    private void updateTimerDisplay() {
        // Live update active player's card timer
        updatePlayerCardHighlight(currentActivePlayerName);

        if (isGameActive && gameStartTimeMillis > 0) {
            long elapsedSec = (System.currentTimeMillis() - gameStartTimeMillis) / 1000;
            gameTimeLabel.setText(String.format("MATCH TIME %02d:%02d", elapsedSec / 60, elapsedSec % 60));
        }
        updateEastTimerDisplay();
    }

    /**
     * 30-Second Turn Timeout Handler:
     * TIMEOUT != LOSS!
     * Shows brief 1-second timeout UI, then skips turn to next player.
     */
    private void handleTurnTimeout(String timedOutPlayer) {
        if (!isGameActive) {
            return;
        }

        stopTurnTimer();

        // 1. Flash timeout status on player's card
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                if (card.playerName.equals(timedOutPlayer)) {
                    card.statusLabel.setText("⏰ TIME'S UP!");
                    card.statusLabel.setForeground(DANGER);
                    card.timerLabel.setText("00s");
                    card.timerLabel.setForeground(DANGER);
                }
            }
        }

        boardPanel.setInteractive(false);
        setStatus("⏰ TIME'S UP! " + timedOutPlayer.toUpperCase() + "'S TURN PASSED");

        // 2. 1-second delay before passing turn to next player
        Timer passTimer = new Timer(1000, e -> {
            ((Timer) e.getSource()).stop();

            if (!isGameActive) return;

            if (isAiMode) {
                // Skip turn in AI game
                cancelAiTask();
                String nextPlayer = aiGame.skipTurn();
                boardPanel.clearLastMove();
                boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), nextPlayer);

                updateTurnHud(nextPlayer);
                resetAndStartTurnTimer(nextPlayer);

                if ("AI".equals(nextPlayer)) {
                    scheduleAiMove();
                } else {
                    boardPanel.setInteractive(true);
                }
            } else {
                // In multiplayer, the server is authoritative and will automatically broadcast TURN_TIMEOUT and TURN_CHANGED
            }
        });
        passTimer.setRepeats(false);
        passTimer.start();
    }

    private void updateTurnHud(String currentPlayer) {
        String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
        boolean isPlayerTurn = player.equals(currentPlayer);

        boardPanel.setInteractive(isPlayerTurn);
        updatePlayerCardHighlight(currentPlayer);
        updateEastTurnHud(currentPlayer);
    }

    private void updateMultiplayerTurnHud(String currentPlayer) {
        boolean isMyTurn = currentPlayer.equals(myUsername);
        boardPanel.setInteractive(isMyTurn);
        updatePlayerCardHighlight(currentPlayer);
        updateEastTurnHud(currentPlayer);
    }

    private void handleAiGamePlayerMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isGameActive) return;

        String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        boolean moved = aiGame.makeMove(player, fromRow, fromCol, toRow, toCol);
        if (!moved) {
            setStatus("Invalid move. Select a piece to see valid destinations.");
            return;
        }

        totalMovesInGame++;
        updateEastTimerDisplay();

        boardPanel.setLastMove(fromRow, fromCol, toRow, toCol);

        // Smooth piece animation
        boardPanel.startPieceAnimation(fromRow, fromCol, toRow, toCol, player, () -> {
            boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), aiGame.getCurrentPlayer());

            if (aiGame.isFinished() || aiGame.getBoard().hasPlayerWon(player)) {
                isGameActive = false;
                boardPanel.setInteractive(false);
                stopTurnTimer();
                if (totalGameTimer != null) totalGameTimer.stop();
                long duration = System.currentTimeMillis() - gameStartTimeMillis;
                showGameOverDialog(true, "🏆 YOU WON!\n\nAll 10 pieces reached the target.", duration);
                return;
            }

            // Move completed (both normal hop and single jump): immediately switch turn to AI!
            if ("AI".equals(aiGame.getCurrentPlayer())) {
                updateTurnHud("AI");
                resetAndStartTurnTimer("AI");
                scheduleAiMove();
            }
        });
    }

    private void cancelAiTask() {
        if (aiDelayTimer != null) {
            aiDelayTimer.stop();
            aiDelayTimer = null;
        }
        if (aiThinkingDotsTimer != null) {
            aiThinkingDotsTimer.stop();
        }
        isAiThinking = false;
    }

    private void scheduleAiMove() {
        if (!isGameActive) return;

        isAiThinking = true;
        aiThinkingDotCount = 0;
        if (!aiThinkingDotsTimer.isRunning()) {
            aiThinkingDotsTimer.start();
        }

        int delay = "EASY".equals(aiDifficulty) ? 750 : ("HARD".equals(aiDifficulty) ? 1200 : 950);
        aiDelayTimer = new Timer(delay, e -> executeAiMove());
        aiDelayTimer.setRepeats(false);
        aiDelayTimer.start();
    }

    private static class AiMove {
        final int fromRow;
        final int fromCol;
        final int toRow;
        final int toCol;
        final boolean isJump;
        final double score;

        AiMove(int fromRow, int fromCol, int toRow, int toCol, boolean isJump, double score) {
            this.fromRow = fromRow;
            this.fromCol = fromCol;
            this.toRow = toRow;
            this.toCol = toCol;
            this.isJump = isJump;
            this.score = score;
        }
    }

    private void executeAiMove() {
        if (!isGameActive || !isAiMode || aiGame == null || !"AI".equals(aiGame.getCurrentPlayer())) {
            cancelAiTask();
            return;
        }

        AiMove bestMove = findBestAiMove(aiDifficulty);

        if (bestMove == null) {
            cancelAiTask();
            aiGame.skipTurn();
            String human = myUsername != null ? myUsername : "You";
            updateTurnHud(human);
            resetAndStartTurnTimer(human);
            return;
        }

        boolean moved = aiGame.makeMove("AI", bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol);
        if (!moved) {
            cancelAiTask();
            aiGame.skipTurn();
            String human = myUsername != null ? myUsername : "You";
            updateTurnHud(human);
            resetAndStartTurnTimer(human);
            return;
        }

        totalMovesInGame++;
        updateEastTimerDisplay();

        boardPanel.setLastMove(bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol);

        // Smooth piece animation for AI move
        boardPanel.startPieceAnimation(bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol, "AI", () -> {
            boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), aiGame.getCurrentPlayer());

            if (aiGame.isFinished() || aiGame.getBoard().hasPlayerWon("AI")) {
                isGameActive = false;
                boardPanel.setInteractive(false);
                cancelAiTask();
                stopTurnTimer();
                if (totalGameTimer != null) totalGameTimer.stop();
                long duration = System.currentTimeMillis() - gameStartTimeMillis;
                showGameOverDialog(false, "YOU LOST\n\nAll 10 AI pieces reached the target.", duration);
                return;
            }

            // AI single move completed: immediately switch back to human player
            cancelAiTask();
            String human = myUsername != null ? myUsername : "You";
            updateTurnHud(human);
            resetAndStartTurnTimer(human);
        });
    }

    private static final int[][] DIRECTIONS = {
            {-1, -1}, {-1, 1},
            {0, -2},  {0, 2},
            {1, -1},  {1, 1}
    };

    private AiMove findBestAiMove(String difficulty) {
        List<AiMove> moves = new ArrayList<>();
        Board board = aiGame.getBoard();
        MoveValidator validator = aiGame.getMoveValidator();

        for (int r = 0; r < Board.getRows(); r++) {
            for (int c = 0; c < Board.getCols(); c++) {
                if (!"AI".equals(board.getPiece(r, c))) continue;

                // Normal hops
                for (int[] hop : validator.getValidHopDestinations(r, c)) {
                    double score = evaluateAiMove(r, c, hop[0], hop[1], false, difficulty);
                    moves.add(new AiMove(r, c, hop[0], hop[1], false, score));
                }

                // Single jumps (detect all valid jump destinations across all directions)
                for (int[] jump : validator.getValidJumpDestinations(r, c)) {
                    double score = evaluateAiMove(r, c, jump[0], jump[1], true, difficulty);
                    moves.add(new AiMove(r, c, jump[0], jump[1], true, score));
                }
            }
        }

        if (moves.isEmpty()) return null;

        // Sort descending by score
        moves.sort((a, b) -> Double.compare(b.score, a.score));

        if ("EASY".equals(difficulty)) {
            int pick = Math.min(moves.size() - 1, (int)(Math.random() * 3));
            return moves.get(pick);
        }

        return moves.get(0);
    }



    private double evaluateAiMove(int fromR, int fromC, int toR, int toC, boolean isJump, String difficulty) {
        int forwardProgress = fromR - toR; // Positive = moving towards row 0 (top goal)
        int colDist = Math.abs(toC - 12);  // Distance from vertical centerline

        boolean entersTarget = isTopCorner(toR, toC) && !isTopCorner(fromR, fromC);
        boolean leavesTarget = isTopCorner(fromR, fromC) && !isTopCorner(toR, toC);
        boolean leavesHome = isBottomCorner(fromR, fromC) && !isBottomCorner(toR, toC);

        if (leavesTarget) {
            return -200; // Never leave target corner once in
        }

        double score;
        if ("EASY".equals(difficulty)) {
            score = forwardProgress * 5 - colDist * 0.4 + (isJump ? 4 : 0);
            if (entersTarget) score += 30;
            score += (Math.random() * 8 - 4);
        } else if ("HARD".equals(difficulty)) {
            score = forwardProgress * 18 - colDist * 1.8;
            if (isJump) score += 16;
            if (entersTarget) score += 80;
            if (isTopCorner(toR, toC)) {
                score += (4 - toR) * 15;
            }
            if (leavesHome) {
                score += (fromR - 12) * 16;
            }
        } else { // MEDIUM
            score = forwardProgress * 12 - colDist * 1.0;
            if (isJump) score += 8;
            if (entersTarget) score += 50;
            if (leavesHome) score += 18;
            score += Math.random() * 2;
        }

        return score;
    }

    private boolean isTopCorner(int r, int c) {
        if (r < 0 || r > 3) return false;
        int dist = r;
        return c >= 12 - dist && c <= 12 + dist && (r + c) % 2 == 0;
    }

    private boolean isBottomCorner(int r, int c) {
        if (r < 13 || r > 16) return false;
        int dist = 16 - r;
        return c >= 12 - dist && c <= 12 + dist && (r + c) % 2 == 0;
    }

    // ------------------------------------------------------------------
    // GAME OVER & RESULT SCREEN
    // ------------------------------------------------------------------

    private void showGameOverDialog(boolean playerWon, String titleAndMsg, long durationMillis) {
        JDialog dialog = new JDialog(this, playerWon ? "Victory!" : "Game Over", true);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(BG);

        // Confetti celebration particles when player won
        ConfettiOverlayPanel confetti = playerWon ? new ConfettiOverlayPanel() : null;

        JPanel content = new JPanel();
        content.setBackground(PANEL);
        content.setOpaque(true);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(playerWon ? CANDY_YELLOW : PANEL_BORDER, 3),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)
        ));

        JLabel iconLabel = new JLabel(playerWon ? "🏆" : "♟");
        iconLabel.setFont(new Font("SansSerif", Font.PLAIN, playerWon ? 48 : 52));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(iconLabel);

        content.add(Box.createVerticalStrut(8));

        String[] lines = titleAndMsg.split("\n\n");
        String headerText = lines[0];
        String subText = lines.length > 1 ? lines[1] : (playerWon ? "All 10 pieces reached the target!" : "Nice effort! Better luck next time.");

        JLabel titleLabel = new JLabel(playerWon ? "VICTORY!" : "GAME OVER");
        titleLabel.setFont(HERO_FONT);
        titleLabel.setForeground(playerWon ? CANDY_PURPLE : CANDY_RED);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(titleLabel);

        content.add(Box.createVerticalStrut(4));

        // Rating stars: 4 stars for victory!
        JLabel starsLabel = new JLabel(playerWon ? "⭐  ⭐  ⭐  ⭐" : "⭐");
        starsLabel.setFont(new Font("SansSerif", Font.PLAIN, 22));
        starsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(starsLabel);

        if (!subText.isEmpty()) {
            content.add(Box.createVerticalStrut(8));
            JLabel msgLabel = new JLabel(subText);
            msgLabel.setFont(BODY_FONT);
            msgLabel.setForeground(TEXT);
            msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(msgLabel);
        }

        content.add(Box.createVerticalStrut(14));

        long elapsedSec = durationMillis / 1000;
        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        statsRow.setOpaque(false);

        JLabel timeLabel = new JLabel(String.format("⏱ Time: %02d:%02d", elapsedSec / 60, elapsedSec % 60));
        timeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        timeLabel.setForeground(CANDY_PURPLE);
        statsRow.add(timeLabel);

        JLabel movesLabel = new JLabel("♟ Moves: " + totalMovesInGame);
        movesLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        movesLabel.setForeground(CANDY_PURPLE);
        statsRow.add(movesLabel);

        content.add(statsRow);

        content.add(Box.createVerticalStrut(22));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnRow.setOpaque(false);

        // PLAY AGAIN -> Green #45C85A
        JButton playAgainBtn = createGameButton("▶ PLAY AGAIN", CANDY_GREEN, GREEN_HOVER, 140, 42);
        playAgainBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            if (isAiMode) {
                startAiGame(aiDifficulty);
            } else {
                if (currentRoomId != null && client != null && client.isConnected()) {
                    client.send("LOBBY");
                    cardLayout.show(cards, LOBBY);
                } else {
                    cardLayout.show(cards, MAIN_MENU);
                }
            }
        });

        // MAIN MENU -> Cyan #20BFEF
        JButton menuBtn = createGameButton("🏠 MAIN MENU", CANDY_CYAN, CYAN_HOVER, 140, 42);
        menuBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });

        // EXIT -> Red #F44336
        JButton exitBtn = createGameButton("🚪 EXIT", CANDY_RED, RED_HOVER, 100, 42);
        exitBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });

        btnRow.add(playAgainBtn);
        btnRow.add(menuBtn);
        btnRow.add(exitBtn);
        content.add(btnRow);

        if (confetti != null) {
            confetti.setLayout(new BorderLayout());
            confetti.add(content, BorderLayout.CENTER);
            dialog.add(confetti, BorderLayout.CENTER);
        } else {
            dialog.add(content, BorderLayout.CENTER);
        }

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (confetti != null) confetti.stop();
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateEastTurnHud(String activePlayer) {
        String localHuman = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
        boolean isMyTurn = localHuman.equals(activePlayer);
        eastTurnPlayerLabel.setText(activePlayer != null ? activePlayer : "Player");

        if (isMyTurn) {
            eastTurnBadgeLabel.setText("⭐ YOUR TURN");
            eastTurnBadgeLabel.setForeground(new Color(0x7A4B00));
            eastTurnBadgeLabel.setBackground(CANDY_YELLOW);
            eastStatusNoticeLabel.setText("Select a marble to move");
        } else {
            eastTurnBadgeLabel.setText("⏳ WAITING...");
            eastTurnBadgeLabel.setForeground(MUTED);
            eastTurnBadgeLabel.setBackground(BG_ALT);
            if ("AI".equals(activePlayer)) {
                eastStatusNoticeLabel.setText("AI is planning move...");
            } else {
                eastStatusNoticeLabel.setText((activePlayer != null ? activePlayer : "Opponent") + " is thinking...");
            }
        }

        updateEastTimerDisplay();
    }

    private void updateEastTimerDisplay() {
        eastTurnTimerLabel.setText(String.format("%02ds", turnSecondsRemaining));
        if (turnSecondsRemaining <= 5) {
            eastTurnTimerLabel.setForeground(CANDY_RED);
        } else if (turnSecondsRemaining <= 10) {
            eastTurnTimerLabel.setForeground(CANDY_ORANGE);
        } else {
            eastTurnTimerLabel.setForeground(CANDY_GREEN);
        }

        if (isGameActive && gameStartTimeMillis > 0) {
            long elapsedSec = (System.currentTimeMillis() - gameStartTimeMillis) / 1000;
            eastMatchTimeLabel.setText(String.format("⏱ %02d:%02d", elapsedSec / 60, elapsedSec % 60));
        }
        eastMoveCountLabel.setText("♟ Moves: " + totalMovesInGame);
    }

    private void sendQuickEmote(String emote) {
        if (!isAiMode && currentRoomId != null && client != null && client.isConnected()) {
            client.send("BROADCAST", currentRoomId, myUsername + ": " + emote);
            setStatus("Sent emote: " + emote);
        } else {
            setStatus("Emote: " + emote);
            if (isAiMode) {
                Timer t = new Timer(800, e -> {
                    ((Timer) e.getSource()).stop();
                    setStatus("🤖 AI: 👍 Good game!");
                });
                t.setRepeats(false);
                t.start();
            }
        }
    }

    private void showChatDialog() {
        JDialog chatDialog = new JDialog(this, "Match Chat & Emotes", false);
        chatDialog.setSize(380, 440);
        chatDialog.setLocationRelativeTo(this);
        chatDialog.setLayout(new BorderLayout(8, 8));
        chatDialog.getContentPane().setBackground(BG);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JTextArea chatHistory = new JTextArea();
        chatHistory.setEditable(false);
        chatHistory.setFont(BODY_FONT);
        chatHistory.setBackground(PANEL_LIGHT);
        chatHistory.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        chatHistory.append("💬 Match Chat\n");
        chatHistory.append("-----------------------------\n");
        if (isAiMode) {
            chatHistory.append("System: You are playing against AI.\n");
        } else {
            chatHistory.append("System: Connected to room " + currentRoomId + ".\n");
        }

        JScrollPane scroll = new JScrollPane(chatHistory);
        scroll.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1));
        content.add(scroll, BorderLayout.CENTER);

        JPanel emotesBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        emotesBar.setOpaque(false);
        String[] quickies = {"👏", "🔥", "🎉", "🤔", "👋", "🚀", "❤️"};
        for (String q : quickies) {
            JButton qb = new JButton(q);
            qb.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            qb.setMargin(new Insets(2, 6, 2, 6));
            qb.setFocusPainted(false);
            qb.setContentAreaFilled(false);
            qb.setCursor(new Cursor(Cursor.HAND_CURSOR));
            qb.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1));
            qb.addActionListener(e -> {
                sendQuickEmote(q);
                chatHistory.append("You: " + q + "\n");
            });
            emotesBar.add(qb);
        }

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        JTextField inputField = new JTextField();
        inputField.setFont(BODY_FONT);
        JButton sendBtn = createGameButton("SEND", CANDY_PURPLE, PURPLE_HOVER, 80, 36);

        ActionListener sendAction = e -> {
            String text = inputField.getText().trim();
            if (!text.isEmpty()) {
                inputField.setText("");
                chatHistory.append("You: " + text + "\n");
                if (!isAiMode && currentRoomId != null && client != null && client.isConnected()) {
                    client.send("BROADCAST", currentRoomId, myUsername + ": " + text);
                } else if (isAiMode) {
                    Timer t = new Timer(600, evt -> {
                        ((Timer) evt.getSource()).stop();
                        chatHistory.append("AI: Good move! Let's see your next turn.\n");
                    });
                    t.setRepeats(false);
                    t.start();
                }
            }
        };
        sendBtn.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        JPanel southBox = new JPanel(new BorderLayout(0, 6));
        southBox.setOpaque(false);
        southBox.add(emotesBar, BorderLayout.NORTH);
        southBox.add(inputRow, BorderLayout.SOUTH);
        content.add(southBox, BorderLayout.SOUTH);

        chatDialog.add(content, BorderLayout.CENTER);
        chatDialog.setVisible(true);
    }

    private void onHintClicked() {
        if (!isGameActive) {
            setStatus("No active game in progress.");
            return;
        }
        String human = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
        if (isAiMode && aiGame != null) {
            if (!human.equals(aiGame.getCurrentPlayer())) {
                setStatus("Wait for AI to finish its turn before asking for a hint.");
                return;
            }
            Board board = aiGame.getBoard();
            MoveValidator validator = aiGame.getMoveValidator();
            int targetR = 16, targetC = 12;
            int bestFromR = -1, bestFromC = -1, bestToR = -1, bestToC = -1;
            double bestProgress = -999;

            for (int r = 0; r < Board.getRows(); r++) {
                for (int c = 0; c < Board.getCols(); c++) {
                    if (!human.equals(board.getPiece(r, c))) continue;

                    for (int[] hop : validator.getValidHopDestinations(r, c)) {
                        double distOld = Math.hypot(r - targetR, (c - targetC) * 0.866);
                        double distNew = Math.hypot(hop[0] - targetR, (hop[1] - targetC) * 0.866);
                        double gain = distOld - distNew;
                        if (gain > bestProgress) {
                            bestProgress = gain;
                            bestFromR = r; bestFromC = c;
                            bestToR = hop[0]; bestToC = hop[1];
                        }
                    }

                    for (int[] jump : validator.getValidJumpDestinations(r, c)) {
                        double distOld = Math.hypot(r - targetR, (c - targetC) * 0.866);
                        double distNew = Math.hypot(jump[0] - targetR, (jump[1] - targetC) * 0.866);
                        double gain = (distOld - distNew) + 0.5;
                        if (gain > bestProgress) {
                            bestProgress = gain;
                            bestFromR = r; bestFromC = c;
                            bestToR = jump[0]; bestToC = jump[1];
                        }
                    }
                }
            }

            if (bestFromR != -1) {
                boardPanel.selectCell(bestFromR, bestFromC);
                setStatus(String.format("💡 HINT: Move marble at (%d,%d) to (%d,%d)!", bestFromR, bestFromC, bestToR, bestToC));
            } else {
                setStatus("💡 Tip: Click any of your colored marbles to see valid move destinations.");
            }
        } else {
            setStatus("💡 Tip: Click your marble to show highlighted yellow/cyan hop and purple jump targets.");
        }
    }

    private void onPauseClicked() {
        if (!isGameActive) {
            setStatus("No active game in progress.");
            return;
        }
        JDialog pauseDialog = new JDialog(this, "Game Paused", true);
        pauseDialog.setLayout(new BorderLayout());
        pauseDialog.getContentPane().setBackground(BG);

        JPanel content = new JPanel();
        content.setBackground(PANEL);
        content.setOpaque(true);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CANDY_PURPLE, 2),
                BorderFactory.createEmptyBorder(24, 30, 24, 30)
        ));

        JLabel icon = new JLabel("⏸");
        icon.setFont(new Font("SansSerif", Font.BOLD, 40));
        icon.setForeground(CANDY_PURPLE);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(icon);

        JLabel title = new JLabel("GAME PAUSED");
        title.setFont(TITLE_FONT);
        title.setForeground(TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(18));

        JButton resumeBtn = createGameButton("▶ RESUME", CANDY_GREEN, GREEN_HOVER, 180, 42);
        resumeBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        resumeBtn.addActionListener(e -> pauseDialog.dispose());
        content.add(resumeBtn);
        content.add(Box.createVerticalStrut(10));

        JButton settingsBtn = createGameButton("⚙ SETTINGS", CANDY_CYAN, CYAN_HOVER, 180, 42);
        settingsBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        settingsBtn.addActionListener(e -> {
            pauseDialog.dispose();
            showSettingsDialog();
        });
        content.add(settingsBtn);
        content.add(Box.createVerticalStrut(10));

        JButton resignBtn = createGameButton("🏳 RESIGN / EXIT", CANDY_RED, RED_HOVER, 180, 42);
        resignBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        resignBtn.addActionListener(e -> {
            pauseDialog.dispose();
            handlePlayerVoluntaryExit();
        });
        content.add(resignBtn);

        pauseDialog.add(content, BorderLayout.CENTER);
        pauseDialog.pack();
        pauseDialog.setLocationRelativeTo(this);
        pauseDialog.setVisible(true);
    }

    private void onResetClicked() {
        if (!isGameActive) {
            setStatus("No active game in progress.");
            return;
        }
        int opt = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to reset the current match?",
                "Reset Match",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (opt == JOptionPane.YES_OPTION) {
            if (isAiMode) {
                startAiGame(aiDifficulty);
                setStatus("Match restarted.");
            } else {
                handlePlayerVoluntaryExit();
            }
        }
    }

    private void cleanupActiveGame() {
        isGameActive = false;
        cancelAiTask();
        stopTurnTimer();
        if (totalGameTimer != null) {
            totalGameTimer.stop();
            totalGameTimer = null;
        }
        boardPanel.setInteractive(false);
        boardPanel.clearLastMove();
    }

    // ------------------------------------------------------------------
    // EXIT CONFIRMATION & SAFE APPLICATION CLOSING
    // ------------------------------------------------------------------

    private boolean showExitConfirmationDialog() {
        JDialog dialog = new JDialog(this, "Exit Game?", true);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(BG);

        JPanel content = new JPanel();
        content.setBackground(PANEL);
        content.setOpaque(true);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 2),
                BorderFactory.createEmptyBorder(24, 32, 24, 32)
        ));

        JLabel titleLbl = new JLabel("EXIT GAME?");
        titleLbl.setFont(TITLE_FONT);
        titleLbl.setForeground(CANDY_RED);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(titleLbl);

        content.add(Box.createVerticalStrut(14));

        JLabel msg1 = new JLabel("Are you sure you want to leave the current game?");
        msg1.setFont(BODY_FONT);
        msg1.setForeground(TEXT);
        msg1.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(msg1);

        content.add(Box.createVerticalStrut(6));

        JLabel msg2 = new JLabel("Leaving the game will forfeit the match.");
        msg2.setFont(new Font("SansSerif", Font.BOLD, 13));
        msg2.setForeground(CANDY_ORANGE);
        msg2.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(msg2);

        content.add(Box.createVerticalStrut(24));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);

        JButton continueBtn = createGameButton("CONTINUE PLAYING", CANDY_GREEN, GREEN_HOVER, 170, 44);
        JButton exitBtn = createGameButton("LEAVE GAME", CANDY_RED, RED_HOVER, 150, 44);

        final boolean[] confirmed = {false};

        continueBtn.addActionListener(e -> {
            confirmed[0] = false;
            dialog.dispose();
        });

        exitBtn.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });

        buttons.add(continueBtn);
        buttons.add(exitBtn);
        content.add(buttons);

        dialog.add(content, BorderLayout.CENTER);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        return confirmed[0];
    }

    private void handlePlayerVoluntaryExit() {
        if (!isGameActive) {
            cardLayout.show(cards, PLAY_MENU);
            return;
        }

        boardPanel.setInteractive(false);
        boolean confirmed = showExitConfirmationDialog();

        if (!confirmed) {
            // Resume game
            String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
            if (player.equals(currentActivePlayerName)) {
                boardPanel.setInteractive(true);
            }
            return;
        }

        // Confirmed exit -> Count as loss/forfeit
        long duration = System.currentTimeMillis() - gameStartTimeMillis;
        cleanupActiveGame();

        if (isAiMode) {
            showGameOverDialog(false, "YOU LOST\n\nPlayer left the game.", duration);
        } else {
            if (currentRoomId != null && client != null && client.isConnected()) {
                client.send("LEAVE_ROOM", currentRoomId);
            }
            showGameOverDialog(false, "YOU LOST\n\nPlayer left the game.", duration);
        }
    }

    private String getOpponentName() {
        for (String p : currentRoomPlayers) {
            if (!p.equals(myUsername)) return p;
        }
        return "Opponent";
    }

    private void handleApplicationClosing() {
        if (isGameActive) {
            boardPanel.setInteractive(false);
            boolean confirmed = showExitConfirmationDialog();
            if (!confirmed) {
                // Resume game
                String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
                if (player.equals(currentActivePlayerName)) {
                    boardPanel.setInteractive(true);
                }
                return;
            }

            // Confirmed exit
            cleanupActiveGame();
            if (!isAiMode && currentRoomId != null && client != null && client.isConnected()) {
                client.send("LEAVE_ROOM", currentRoomId);
            }
        }

        dispose();
        System.exit(0);
    }

    // ------------------------------------------------------------------
    // 5. SETTINGS SCREEN & SETTINGS DIALOG
    // ------------------------------------------------------------------

    private JCheckBox createThemedCheckBox(String text, boolean selected) {
        JCheckBox cb = new JCheckBox(text, selected);
        cb.setFont(new Font("SansSerif", Font.BOLD, 13));
        cb.setForeground(TEXT);
        cb.setOpaque(false);
        cb.setFocusPainted(false);
        cb.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return cb;
    }

    private JPanel createSettingsForm(boolean isDialog, JDialog parentDialog) {
        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        card.setPreferredSize(new Dimension(540, 520));
        card.setMaximumSize(new Dimension(560, 530));

        // 1. Header with Star Logo, Title, Subtitle, and Marbles Bar
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(Component.CENTER_ALIGNMENT);

        StarLogoPanel logo = new StarLogoPanel(40);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(logo);
        header.add(Box.createVerticalStrut(6));

        JLabel titleLbl = new JLabel("⚙   GAME SETTINGS & OPTIONS");
        titleLbl.setFont(TITLE_FONT);
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(titleLbl);
        header.add(Box.createVerticalStrut(2));

        JLabel subLbl = new JLabel("Customize Audio, Server & Player Profile");
        subLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subLbl.setForeground(MUTED);
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(subLbl);
        header.add(Box.createVerticalStrut(8));

        DecorativeMarblesBar marbleBar = new DecorativeMarblesBar();
        marbleBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(marbleBar);
        header.add(Box.createVerticalStrut(12));

        card.add(header);

        // Scrollable / stacked content area for settings sections
        JPanel sections = new JPanel();
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.setOpaque(false);

        // ---- SECTION 1: AUDIO & SOUND EFFECTS (CYAN) ----
        JPanel audioCard = cardPanel();
        audioCard.setLayout(new BoxLayout(audioCard, BoxLayout.Y_AXIS));
        audioCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        audioCard.setMaximumSize(new Dimension(520, 135));

        JLabel audioHdr = new JLabel("🔊   AUDIO & SOUND EFFECTS");
        audioHdr.setFont(SECTION_FONT);
        audioHdr.setForeground(CANDY_CYAN);
        audioCard.add(audioHdr);
        audioCard.add(Box.createVerticalStrut(6));

        JCheckBox sfxBox = createThemedCheckBox("Sound Effects (SFX) & Move Chimes", soundFxEnabled);
        JCheckBox musicBox = createThemedCheckBox("Background Ambience & Music", musicEnabled);

        JPanel volRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        volRow.setOpaque(false);
        JLabel volIcon = new JLabel("🔉");
        volIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 15));
        JLabel volLabel = new JLabel("Volume:");
        volLabel.setFont(BODY_FONT);
        volLabel.setForeground(TEXT);

        JSlider volSlider = new JSlider(0, 100, audioVolume);
        volSlider.setOpaque(false);
        volSlider.setPreferredSize(new Dimension(170, 24));

        JLabel volPercentLabel = new JLabel(audioVolume + "%");
        volPercentLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        volPercentLabel.setForeground(CANDY_PURPLE);
        volPercentLabel.setPreferredSize(new Dimension(45, 20));

        volSlider.addChangeListener(e -> volPercentLabel.setText(volSlider.getValue() + "%"));

        JButton testSfxBtn = new JButton("▶ Test");
        styleButton(testSfxBtn, CANDY_CYAN);
        testSfxBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        testSfxBtn.setPreferredSize(new Dimension(65, 26));
        testSfxBtn.addActionListener(e -> Toolkit.getDefaultToolkit().beep());

        volRow.add(volIcon);
        volRow.add(volLabel);
        volRow.add(volSlider);
        volRow.add(volPercentLabel);
        volRow.add(testSfxBtn);

        audioCard.add(sfxBox);
        audioCard.add(Box.createVerticalStrut(3));
        audioCard.add(musicBox);
        audioCard.add(Box.createVerticalStrut(4));
        audioCard.add(volRow);

        sections.add(audioCard);
        sections.add(Box.createVerticalStrut(8));

        // ---- SECTION 2: SERVER & NETWORK (ORANGE) ----
        JPanel connCard = cardPanel();
        connCard.setLayout(new BoxLayout(connCard, BoxLayout.Y_AXIS));
        connCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        connCard.setMaximumSize(new Dimension(520, 135));

        JLabel connHdr = new JLabel("🌐   SERVER & NETWORK CONNECTION");
        connHdr.setFont(SECTION_FONT);
        connHdr.setForeground(CANDY_ORANGE);
        connCard.add(connHdr);
        connCard.add(Box.createVerticalStrut(6));

        JPanel connInputs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        connInputs.setOpaque(false);

        JTextField hField = new JTextField(lastHost, 10);
        ThemedInputField hostInput = new ThemedInputField("🌐", hField);
        hostInput.setPreferredSize(new Dimension(240, 36));

        JTextField pField = new JTextField(String.valueOf(lastPort), 5);
        ThemedInputField portInput = new ThemedInputField("🔌", pField);
        portInput.setPreferredSize(new Dimension(130, 36));

        connInputs.add(hostInput);
        connInputs.add(portInput);
        connCard.add(connInputs);
        connCard.add(Box.createVerticalStrut(6));

        JPanel connStatusRow = new JPanel(new BorderLayout());
        connStatusRow.setOpaque(false);

        boolean connected = (client != null && client.isConnected());
        JLabel stBadge = new JLabel(connected ? "● Connected (" + lastHost + ":" + lastPort + ")" : "● Disconnected");
        stBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        stBadge.setForeground(connected ? CANDY_GREEN : MUTED);
        connStatusRow.add(stBadge, BorderLayout.WEST);

        JButton testConnBtn = new JButton("⚡ Test Server");
        styleButton(testConnBtn, CANDY_ORANGE);
        testConnBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        testConnBtn.setPreferredSize(new Dimension(125, 26));
        testConnBtn.addActionListener(e -> {
            stBadge.setText("● Testing connection...");
            stBadge.setForeground(CANDY_YELLOW);
            String testHost = hField.getText().trim();
            int testPort = lastPort;
            try {
                testPort = Integer.parseInt(pField.getText().trim());
            } catch (NumberFormatException ignored) {}
            final int finalPort = testPort;
            connectSocketAsync(testHost, finalPort, () -> {
                stBadge.setText("● Connected (" + testHost + ":" + finalPort + ")");
                stBadge.setForeground(CANDY_GREEN);
                updateHomeServerStatus(true);
            }, err -> {
                stBadge.setText("● Offline (" + testHost + ":" + finalPort + ")");
                stBadge.setForeground(CANDY_RED);
                updateHomeServerStatus(false);
            });
        });
        connStatusRow.add(testConnBtn, BorderLayout.EAST);

        connCard.add(connStatusRow);
        sections.add(connCard);
        sections.add(Box.createVerticalStrut(8));

        // ---- SECTION 3: PLAYER PROFILE (GREEN) ----
        JPanel accCard = cardPanel();
        accCard.setLayout(new BoxLayout(accCard, BoxLayout.Y_AXIS));
        accCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        accCard.setMaximumSize(new Dimension(520, 85));

        JLabel profileHdr = new JLabel("👤   PLAYER PROFILE");
        profileHdr.setFont(SECTION_FONT);
        profileHdr.setForeground(CANDY_GREEN);
        accCard.add(profileHdr);
        accCard.add(Box.createVerticalStrut(6));

        JPanel profileContent = new JPanel(new BorderLayout(10, 0));
        profileContent.setOpaque(false);

        JPanel accInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        accInfo.setOpaque(false);
        accInfo.add(new UserAvatarIcon(myUsername, 32));

        JPanel accTextCol = new JPanel();
        accTextCol.setLayout(new BoxLayout(accTextCol, BoxLayout.Y_AXIS));
        accTextCol.setOpaque(false);

        JLabel accNameLbl = new JLabel(myUsername != null ? "@" + myUsername : "Guest Player (Not Logged In)");
        accNameLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        accNameLbl.setForeground(TEXT);

        JLabel accStatusLbl = new JLabel(myUsername != null ? "Status: Authenticated Player" : "Status: Playing in Guest Mode");
        accStatusLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        accStatusLbl.setForeground(MUTED);

        accTextCol.add(accNameLbl);
        accTextCol.add(accStatusLbl);
        accInfo.add(accTextCol);

        profileContent.add(accInfo, BorderLayout.CENTER);

        if (myUsername != null) {
            JButton dlgLogoutBtn = createGameButton("🚪 LOG OUT", CANDY_RED, RED_HOVER, 105, 34);
            dlgLogoutBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
            dlgLogoutBtn.addActionListener(e -> {
                if (parentDialog != null) parentDialog.dispose();
                handleLogoutAction();
            });
            profileContent.add(dlgLogoutBtn, BorderLayout.EAST);
        } else {
            JButton dlgLoginBtn = createGameButton("👤 LOG IN", CANDY_GREEN, GREEN_HOVER, 105, 34);
            dlgLoginBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
            dlgLoginBtn.addActionListener(e -> {
                if (parentDialog != null) parentDialog.dispose();
                authReturnScreen = SETTINGS;
                cardLayout.show(cards, LOGIN);
            });
            profileContent.add(dlgLoginBtn, BorderLayout.EAST);
        }

        accCard.add(profileContent);

        sections.add(accCard);
        sections.add(Box.createVerticalStrut(12));

        card.add(sections);

        // ---- FOOTER ACTION BUTTONS ----
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton saveBtn = createGameButton("💾   SAVE SETTINGS", CANDY_GREEN, GREEN_HOVER, 170, 42);
        saveBtn.addActionListener(e -> {
            soundFxEnabled = sfxBox.isSelected();
            musicEnabled = musicBox.isSelected();
            audioVolume = volSlider.getValue();

            String newHost = hField.getText().trim();
            try {
                int newPort = Integer.parseInt(pField.getText().trim());
                lastHost = newHost;
                lastPort = newPort;
                hostField.setText(newHost);
                portField.setText(String.valueOf(newPort));
            } catch (NumberFormatException ignored) {}

            updateSettingsStatus();
            setStatus("Settings saved successfully.");
            if (parentDialog != null) {
                parentDialog.dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Settings have been successfully saved!", "Settings Saved", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        JButton resetBtn = createGameButton("🔄   DEFAULTS", SECONDARY_BTN, SECONDARY_BTN_HOVER, 135, 42);
        resetBtn.addActionListener(e -> {
            sfxBox.setSelected(true);
            musicBox.setSelected(false);
            volSlider.setValue(80);
            volPercentLabel.setText("80%");
        });

        btnRow.add(saveBtn);
        btnRow.add(resetBtn);

        if (isDialog) {
            JButton closeBtn = createGameButton("✕   CLOSE", CANDY_CYAN, CYAN_HOVER, 120, 42);
            closeBtn.addActionListener(e -> parentDialog.dispose());
            btnRow.add(closeBtn);
        } else {
            JButton backBtn = createGameButton("←   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 150, 42);
            backBtn.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
            btnRow.add(backBtn);
        }

        card.add(btnRow);
        return card;
    }

    private JPanel buildSettingsPanel() {
        JPanel form = createSettingsForm(false, null);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(form);
        return wrapWithGear(center);
    }

    private void showSettingsDialog() {
        JDialog dialog = new JDialog(this, "Game Settings & Preferences", true);
        dialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(createSettingsForm(true, dialog));

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateSettingsStatus() {
        if (myUsername != null) {
            settingsAccountLabel.setText("👤 Account: Logged in as " + myUsername);
            settingsLogoutButton.setEnabled(true);
        } else {
            settingsAccountLabel.setText("👤 Account: Guest (Not Logged In)");
            settingsLogoutButton.setEnabled(false);
        }

        if (client != null && client.isConnected()) {
            settingsServerLabel.setText("🔌 Server: Connected (" + lastHost + ":" + lastPort + ")");
            connectStatusBadge.setText("● Connected (" + lastHost + ":" + lastPort + ")");
            connectStatusBadge.setForeground(CANDY_GREEN);
        } else {
            settingsServerLabel.setText("🔌 Server: Disconnected");
            connectStatusBadge.setText("● Disconnected");
            connectStatusBadge.setForeground(MUTED);
        }
    }

    private void updateLobbyHeader() {
        if (myUsername != null) {
            lobbyUserProfileLabel.setText("👤 @" + myUsername);
        } else {
            lobbyUserProfileLabel.setText("👤 Guest");
        }

        boolean connected = (client != null && client.isConnected());
        lobbyConnectionLabel.setText(connected ? "● Connected (" + lastHost + ":" + lastPort + ")" : "● Disconnected");
        lobbyConnectionLabel.setForeground(connected ? CANDY_GREEN : MUTED);
    }

    private void handleLogoutAction() {
        if (client != null && client.isConnected()) {
            client.send("LOGOUT");
        }
        resetSessionState();
        updateSettingsStatus();
        updateLobbyHeader();
        cleanupActiveGame();
        setStatus("Logged out.");
        cardLayout.show(cards, LOGIN);
    }

    // ------------------------------------------------------------------
    // 6. CONNECT SCREEN
    // ------------------------------------------------------------------

    private JPanel buildConnectPanel() {
        JPanel root = basePanel();

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel mainTitle = new JLabel("CHINESE CHECKERS");
        mainTitle.setFont(HERO_FONT);
        mainTitle.setForeground(CANDY_PURPLE);
        mainTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(mainTitle);
        header.add(Box.createVerticalStrut(4));
        JLabel sub = new JLabel("Connect to Game Server");
        sub.setFont(SECTION_FONT);
        sub.setForeground(CANDY_PINK);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(sub);
        root.add(header, BorderLayout.NORTH);

        JPanel card = cardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints c = gbc();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        connectStatusBadge.setFont(new Font("SansSerif", Font.BOLD, 13));
        connectStatusBadge.setForeground(MUTED);
        connectStatusBadge.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridwidth = 2;
        card.add(connectStatusBadge, c);

        c.gridy++;
        c.gridwidth = 1;
        JLabel serverLabel = new JLabel("Server IP / Host");
        JLabel portLabel = new JLabel("Port");
        JLabel userLabel = new JLabel("Username");
        JLabel passLabel = new JLabel("Password");

        styleLabel(serverLabel);
        styleLabel(portLabel);
        styleLabel(userLabel);
        styleLabel(passLabel);

        styleTextField(hostField);
        styleTextField(portField);
        styleTextField(connectUserField);
        styleTextField(connectPassField);

        card.add(serverLabel, c);
        c.gridx = 1;
        card.add(hostField, c);

        c.gridx = 0;
        c.gridy++;
        card.add(portLabel, c);
        c.gridx = 1;
        card.add(portField, c);

        c.gridx = 0;
        c.gridy++;
        card.add(userLabel, c);
        c.gridx = 1;
        card.add(connectUserField, c);

        c.gridx = 0;
        c.gridy++;
        card.add(passLabel, c);
        c.gridx = 1;
        card.add(connectPassField, c);

        // Show/Hide password checkbox
        c.gridx = 1;
        c.gridy++;
        JCheckBox showPass = new JCheckBox("Show Password");
        showPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
        showPass.setForeground(MUTED);
        showPass.setOpaque(false);
        final char defaultEcho = connectPassField.getEchoChar();
        showPass.addActionListener(e -> {
            connectPassField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho);
        });
        card.add(showPass, c);

        // CONNECT BUTTON -> CANDY_PURPLE
        JButton connectBtn = createGameButton("🔌   CONNECT", CANDY_PURPLE, PURPLE_HOVER, 280, 44);
        connectBtn.addActionListener(e -> onConnectClicked());

        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 2;
        c.insets = new Insets(14, 4, 4, 4);
        card.add(connectBtn, c);

        // LOGIN & REGISTER BUTTONS
        JButton loginBtn = createGameButton("👤   LOGIN", CANDY_GREEN, GREEN_HOVER, 135, 42);
        JButton regBtn = createGameButton("📝   REGISTER", CANDY_PINK, PINK_HOVER, 135, 42);

        loginBtn.addActionListener(e -> onLoginClicked());
        regBtn.addActionListener(e -> {
            regUserField.setText(connectUserField.getText().trim());
            regPassField.setText(new String(connectPassField.getPassword()));
            cardLayout.show(cards, REGISTER);
        });

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 10, 0));
        btnRow.setOpaque(false);
        btnRow.add(loginBtn);
        btnRow.add(regBtn);

        c.gridy++;
        c.insets = new Insets(8, 4, 4, 4);
        card.add(btnRow, c);

        // Play Offline / AI button
        JButton offlineBtn = createGameButton("🎮   PLAY OFFLINE / MAIN MENU", CANDY_CYAN, CYAN_HOVER, 280, 42);
        offlineBtn.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
        c.gridy++;
        c.insets = new Insets(8, 4, 4, 4);
        card.add(offlineBtn, c);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        root.add(center, BorderLayout.CENTER);

        JLabel footer = new JLabel("Default local server: localhost : 5000");
        footer.setForeground(MUTED);
        footer.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        return wrapWithGear(root);
    }

    // ------------------------------------------------------------------
    // 7. LOGIN SCREEN
    // ------------------------------------------------------------------

    private JPanel buildLoginPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel();
        root.setLayout(new BorderLayout());

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(410, 560));
        card.setMaximumSize(new Dimension(430, 570));
        card.setBorder(BorderFactory.createEmptyBorder(24, 36, 24, 36));

        // 1. Star Logo
        StarLogoPanel logo = new StarLogoPanel(54);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);

        card.add(Box.createVerticalStrut(6));

        // 2. Title & Subtitle
        JLabel title = new JLabel("CHINESE CHECKERS");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(2));

        JLabel sub = new JLabel("PLAYER LOGIN");
        sub.setFont(new Font("SansSerif", Font.BOLD, 13));
        sub.setForeground(CANDY_PINK);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(6));

        // 3. Decorative Marbles Row
        DecorativeMarblesBar marblesBar = new DecorativeMarblesBar();
        marblesBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(marblesBar);

        card.add(Box.createVerticalStrut(8));

        // 4. Error Label
        loginErrorLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        loginErrorLabel.setForeground(CANDY_RED);
        loginErrorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(loginErrorLabel);

        card.add(Box.createVerticalStrut(8));

        // 5. Username field with icon
        ThemedInputField userInput = new ThemedInputField("👤", loginUserField);
        userInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(userInput);

        card.add(Box.createVerticalStrut(10));

        // 6. Password field with icon
        ThemedInputField passInput = new ThemedInputField("🔒", loginPassField);
        passInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(passInput);

        card.add(Box.createVerticalStrut(6));

        // 7. Show password checkbox
        JPanel checkRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        checkRow.setOpaque(false);
        checkRow.setMaximumSize(new Dimension(340, 24));
        checkRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JCheckBox showPass = new JCheckBox("Show Password");
        showPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
        showPass.setForeground(MUTED);
        showPass.setOpaque(false);
        showPass.setFocusPainted(false);
        final char defaultEcho = loginPassField.getEchoChar();
        showPass.addActionListener(e -> {
            loginPassField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho);
        });
        checkRow.add(showPass);
        card.add(checkRow);

        card.add(Box.createVerticalStrut(16));

        // 8. LOG IN BUTTON
        JButton loginButton = createGameButton("👤   LOG IN", CANDY_PURPLE, PURPLE_HOVER, 330, 46);
        loginButton.setFont(BUTTON_FONT);
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.addActionListener(e -> onLoginClicked());
        loginPassField.addActionListener(e -> onLoginClicked());
        loginUserField.addActionListener(e -> onLoginClicked());
        card.add(loginButton);

        card.add(Box.createVerticalStrut(10));

        // 9. CREATE ACCOUNT BUTTON
        JButton registerButton = createGameButton("📝   CREATE NEW ACCOUNT", CANDY_PINK, PINK_HOVER, 330, 44);
        registerButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.addActionListener(e -> {
            regUserField.setText(loginUserField.getText().trim());
            regPassField.setText(new String(loginPassField.getPassword()));
            regConfirmPassField.setText("");
            regErrorLabel.setText(" ");
            cardLayout.show(cards, REGISTER);
        });
        card.add(registerButton);

        card.add(Box.createVerticalStrut(10));

        // 10. MAIN MENU BUTTON
        JButton menuBtn = createGameButton("🏠   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 330, 42);
        menuBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
        card.add(menuBtn);

        center.add(card);
        root.add(center, BorderLayout.CENTER);

        // Settings gear in bottom-right corner
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        bottomBar.setOpaque(false);
        bottomBar.add(createSettingsGearButton());
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    // ------------------------------------------------------------------
    // 8. REGISTRATION SCREEN
    // ------------------------------------------------------------------

    private JPanel buildRegisterPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel();
        root.setLayout(new BorderLayout());

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(410, 610));
        card.setMaximumSize(new Dimension(430, 620));
        card.setBorder(BorderFactory.createEmptyBorder(22, 36, 22, 36));

        // 1. Star Logo
        StarLogoPanel logo = new StarLogoPanel(50);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);

        card.add(Box.createVerticalStrut(4));

        // 2. Title & Subtitle
        JLabel title = new JLabel("CHINESE CHECKERS");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(2));

        JLabel sub = new JLabel("CREATE NEW ACCOUNT");
        sub.setFont(new Font("SansSerif", Font.BOLD, 13));
        sub.setForeground(CANDY_PINK);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(6));

        // 3. Decorative Marbles Row
        DecorativeMarblesBar marblesBar = new DecorativeMarblesBar();
        marblesBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(marblesBar);

        card.add(Box.createVerticalStrut(6));

        // 4. Error Label
        regErrorLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        regErrorLabel.setForeground(CANDY_RED);
        regErrorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(regErrorLabel);

        card.add(Box.createVerticalStrut(6));

        // 5. Username input with icon
        ThemedInputField userInput = new ThemedInputField("👤", regUserField);
        userInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(userInput);

        card.add(Box.createVerticalStrut(8));

        // 6. Password input with icon
        ThemedInputField passInput = new ThemedInputField("🔒", regPassField);
        passInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(passInput);

        card.add(Box.createVerticalStrut(8));

        // 7. Confirm Password input with icon
        ThemedInputField confirmInput = new ThemedInputField("🔒", regConfirmPassField);
        confirmInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(confirmInput);

        card.add(Box.createVerticalStrut(4));

        // 8. Show password checkbox
        JPanel checkRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        checkRow.setOpaque(false);
        checkRow.setMaximumSize(new Dimension(340, 24));
        checkRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JCheckBox showPass = new JCheckBox("Show Password");
        showPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
        showPass.setForeground(MUTED);
        showPass.setOpaque(false);
        showPass.setFocusPainted(false);
        final char defaultEcho = regPassField.getEchoChar();
        showPass.addActionListener(e -> {
            regPassField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho);
            regConfirmPassField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho);
        });
        checkRow.add(showPass);
        card.add(checkRow);

        card.add(Box.createVerticalStrut(14));

        // 9. REGISTER BUTTON
        JButton registerButton = createGameButton("📝   REGISTER ACCOUNT", CANDY_PINK, PINK_HOVER, 330, 46);
        registerButton.setFont(BUTTON_FONT);
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.addActionListener(e -> onRegisterClicked());
        regUserField.addActionListener(e -> onRegisterClicked());
        regPassField.addActionListener(e -> onRegisterClicked());
        regConfirmPassField.addActionListener(e -> onRegisterClicked());
        card.add(registerButton);

        card.add(Box.createVerticalStrut(10));

        // 10. BACK TO LOGIN BUTTON
        JButton backBtn = createGameButton("←   BACK TO LOGIN", CANDY_PURPLE, PURPLE_HOVER, 330, 42);
        backBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> cardLayout.show(cards, LOGIN));
        card.add(backBtn);

        card.add(Box.createVerticalStrut(10));

        // 11. MAIN MENU BUTTON
        JButton menuBtn = createGameButton("🏠   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 330, 40);
        menuBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
        card.add(menuBtn);

        center.add(card);
        root.add(center, BorderLayout.CENTER);

        // Settings gear in bottom-right corner
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        bottomBar.setOpaque(false);
        bottomBar.add(createSettingsGearButton());
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    // Kept as backward compatibility screen for AUTH
    private JPanel buildAuthPanel() {
        return buildLoginPanel();
    }

    // ------------------------------------------------------------------
    // 9. LOBBY SCREEN (AVAILABLE ROOMS & CREATE ROOM)
    // ------------------------------------------------------------------

    private JPanel buildLobbyPanel() {
        JPanel root = basePanel();

        // TOP HEADER
        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setOpaque(false);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);
        JLabel titleLbl = new JLabel("CHINESE CHECKERS");
        titleLbl.setFont(HERO_FONT);
        titleLbl.setForeground(CANDY_PURPLE);
        JLabel subLbl = new JLabel("Multiplayer Lobby");
        subLbl.setFont(SECTION_FONT);
        subLbl.setForeground(CANDY_PINK);
        titlePanel.add(titleLbl);
        titlePanel.add(subLbl);
        topHeader.add(titlePanel, BorderLayout.WEST);

        JPanel userBadgePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        userBadgePanel.setOpaque(false);

        lobbyUserProfileLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        lobbyUserProfileLabel.setForeground(TEXT);

        lobbyConnectionLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        lobbyConnectionLabel.setForeground(CANDY_GREEN);

        userBadgePanel.add(lobbyUserProfileLabel);
        userBadgePanel.add(lobbyConnectionLabel);
        topHeader.add(userBadgePanel, BorderLayout.EAST);

        root.add(topHeader, BorderLayout.NORTH);

        // MAIN CENTER: 2 Columns (Available Rooms & Create Room)
        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);

        // LEFT: Available Rooms
        JPanel roomsCard = cardPanel();
        roomsCard.setLayout(new BorderLayout(8, 8));

        JLabel roomsTitle = new JLabel("AVAILABLE ROOMS");
        roomsTitle.setFont(SECTION_FONT);
        roomsTitle.setForeground(CANDY_PURPLE);
        roomsCard.add(roomsTitle, BorderLayout.NORTH);

        availableRoomsList.setCellRenderer(new RoomCardRenderer());
        availableRoomsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        availableRoomsList.setBackground(PANEL);

        JScrollPane scroll = new JScrollPane(availableRoomsList);
        scroll.setBorder(BorderFactory.createLineBorder(PANEL_BORDER));
        scroll.getViewport().setBackground(PANEL);
        roomsCard.add(scroll, BorderLayout.CENTER);

        JPanel roomButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        roomButtons.setOpaque(false);

        JButton joinRoomBtn = createGameButton("⚔   JOIN ROOM", CANDY_GREEN, GREEN_HOVER, 140, 40);
        joinRoomBtn.addActionListener(e -> onJoinSelectedRoomClicked());

        JButton refreshBtn = new JButton("🔄  REFRESH");
        styleButton(refreshBtn, SECONDARY_BTN);
        refreshBtn.addActionListener(e -> refreshRoomsAndLobby());

        roomButtons.add(joinRoomBtn);
        roomButtons.add(refreshBtn);
        roomsCard.add(roomButtons, BorderLayout.SOUTH);

        center.add(roomsCard);

        // RIGHT: Create Room & Direct Join
        JPanel rightPanel = new JPanel();
        rightPanel.setOpaque(false);
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));

        JPanel createCard = cardPanel();
        createCard.setLayout(new BoxLayout(createCard, BoxLayout.Y_AXIS));
        JLabel createTitle = new JLabel("CREATE ROOM");
        createTitle.setFont(SECTION_FONT);
        createTitle.setForeground(CANDY_PURPLE);
        createCard.add(createTitle);
        createCard.add(Box.createVerticalStrut(10));

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        nameRow.setOpaque(false);
        JLabel nameLbl = new JLabel("Room Name:");
        styleLabel(nameLbl);
        styleTextField(createRoomNameField);
        nameRow.add(nameLbl);
        nameRow.add(createRoomNameField);
        createCard.add(nameRow);

        JPanel maxRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        maxRow.setOpaque(false);
        JLabel maxLbl = new JLabel("Max Players:");
        styleLabel(maxLbl);
        maxPlayersBox.setFont(BODY_FONT);
        maxPlayersBox.setBackground(Color.WHITE);
        maxPlayersBox.setForeground(TEXT);
        maxRow.add(maxLbl);
        maxRow.add(maxPlayersBox);
        createCard.add(maxRow);

        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        modeRow.setOpaque(false);
        JLabel modeLbl = new JLabel("Mode: Chinese Checkers (6-Star)");
        modeLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        modeLbl.setForeground(MUTED);
        modeRow.add(modeLbl);
        createCard.add(modeRow);

        createCard.add(Box.createVerticalStrut(6));

        JButton createBtn = createGameButton("🏠   CREATE ROOM", CANDY_PURPLE, PURPLE_HOVER, 240, 42);
        createBtn.addActionListener(e -> onCreateRoomClicked());
        createCard.add(createBtn);

        rightPanel.add(createCard);
        rightPanel.add(Box.createVerticalStrut(12));

        // Direct Join by Room ID Card
        JPanel directJoinCard = cardPanel();
        directJoinCard.setLayout(new BoxLayout(directJoinCard, BoxLayout.Y_AXIS));
        JLabel directTitle = new JLabel("JOIN DIRECTLY BY ID");
        directTitle.setFont(SECTION_FONT);
        directTitle.setForeground(CANDY_ORANGE);
        directJoinCard.add(directTitle);
        directJoinCard.add(Box.createVerticalStrut(8));

        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        idRow.setOpaque(false);
        JLabel idLbl = new JLabel("Room ID:");
        styleLabel(idLbl);
        styleTextField(joinRoomField);
        idRow.add(idLbl);
        idRow.add(joinRoomField);

        JButton directJoinBtn = createGameButton("🔑   JOIN BY ID", CANDY_ORANGE, ORANGE_HOVER, 130, 36);
        directJoinBtn.addActionListener(e -> onJoinRoomClicked());
        idRow.add(directJoinBtn);
        directJoinCard.add(idRow);

        rightPanel.add(directJoinCard);
        center.add(rightPanel);

        root.add(center, BorderLayout.CENTER);

        // BOTTOM BAR
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftNav.setOpaque(false);

        JButton logoutBtn = createGameButton("LOG OUT", CANDY_RED, RED_HOVER, 110, 38);
        logoutBtn.addActionListener(e -> handleLogoutAction());

        JButton mainMenuBtn = createGameButton("← MAIN MENU", CANDY_CYAN, CYAN_HOVER, 140, 38);
        mainMenuBtn.addActionListener(e -> {
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });

        leftNav.add(logoutBtn);
        leftNav.add(mainMenuBtn);
        bottomBar.add(leftNav, BorderLayout.WEST);

        bottomBar.add(createSettingsGearButton(), BorderLayout.EAST);
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    private void refreshRoomsAndLobby() {
        if (client != null && client.isConnected()) {
            client.send("LIST_ROOMS");
            client.send("LOBBY");
            setStatus("Refreshed rooms and online players.");
        }
    }

    // ------------------------------------------------------------------
    // 10. ROOM WAITING LOBBY
    // ------------------------------------------------------------------

    private JPanel buildRoomPanel() {
        JPanel root = basePanel();

        // Top Room Info Header Card
        JPanel header = cardPanel();
        header.setLayout(new BorderLayout(12, 4));

        JPanel leftHeader = new JPanel();
        leftHeader.setLayout(new BoxLayout(leftHeader, BoxLayout.Y_AXIS));
        leftHeader.setOpaque(false);

        roomNameHeadingLabel.setFont(HERO_FONT);
        roomNameHeadingLabel.setForeground(CANDY_PURPLE);
        leftHeader.add(roomNameHeadingLabel);

        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        idRow.setOpaque(false);
        roomIdLabel.setFont(SECTION_FONT);
        roomIdLabel.setForeground(TEXT);
        idRow.add(roomIdLabel);

        JButton copyIdBtn = new JButton("📋 Copy ID");
        styleButton(copyIdBtn, SECONDARY_BTN);
        copyIdBtn.addActionListener(e -> copyRoomIdToClipboard());
        idRow.add(copyIdBtn);
        leftHeader.add(idRow);

        header.add(leftHeader, BorderLayout.WEST);

        JPanel rightHeader = new JPanel();
        rightHeader.setLayout(new BoxLayout(rightHeader, BoxLayout.Y_AXIS));
        rightHeader.setOpaque(false);

        roomStatusLabel.setFont(BODY_FONT);
        roomStatusLabel.setForeground(CANDY_PINK);
        roomStatusLabel.setText("● WAITING FOR PLAYERS");

        roomCapacityLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        roomCapacityLabel.setForeground(CANDY_PURPLE);

        rightHeader.add(roomStatusLabel);
        rightHeader.add(Box.createVerticalStrut(4));
        rightHeader.add(roomCapacityLabel);
        header.add(rightHeader, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // Center Players Slots Container
        JPanel center = cardPanel();
        center.setLayout(new BorderLayout(8, 8));

        JLabel playersTitle = new JLabel("PLAYERS IN ROOM");
        playersTitle.setFont(SECTION_FONT);
        playersTitle.setForeground(CANDY_PURPLE);
        center.add(playersTitle, BorderLayout.NORTH);

        roomPlayerSlotsContainer.setOpaque(false);
        roomPlayerSlotsContainer.setLayout(new GridLayout(0, 1, 6, 6));

        JScrollPane scroll = new JScrollPane(roomPlayerSlotsContainer);
        scroll.setBorder(BorderFactory.createLineBorder(PANEL_BORDER));
        scroll.getViewport().setBackground(PANEL);
        center.add(scroll, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);

        // Bottom Actions Bar
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        roomWaitingStatusMsg.setFont(new Font("SansSerif", Font.BOLD, 13));
        roomWaitingStatusMsg.setForeground(CANDY_ORANGE);
        actions.add(roomWaitingStatusMsg);

        // START GAME -> Green #45C85A
        styleButton(startRoomButton, CANDY_GREEN);
        startRoomButton.addActionListener(e -> client.send("START_ROOM", currentRoomId));
        actions.add(startRoomButton);

        // LEAVE ROOM -> Red #F44336
        JButton leaveButton = new JButton("LEAVE ROOM");
        styleButton(leaveButton, CANDY_RED);
        leaveButton.addActionListener(e -> client.send("LEAVE_ROOM", currentRoomId));
        actions.add(leaveButton);

        bottomBar.add(actions, BorderLayout.EAST);
        bottomBar.add(createSettingsGearButton(), BorderLayout.WEST);

        root.add(bottomBar, BorderLayout.SOUTH);
        return root;
    }

    private void updateRoomWaitingLobby() {
        roomNameHeadingLabel.setText("⚔ " + (currentRoomName != null && !currentRoomName.isEmpty() ? currentRoomName : "Room"));
        roomIdLabel.setText("Room ID: " + (currentRoomId != null ? currentRoomId : ""));
        int curCount = currentRoomPlayers.size();
        roomCapacityLabel.setText("Players: " + curCount + " / 6");

        roomPlayerSlotsContainer.removeAll();

        // Joined players
        for (int i = 0; i < curCount; i++) {
            String pName = currentRoomPlayers.get(i);
            boolean isPlayerHost = (i == 0);
            JPanel slot = new JPanel(new BorderLayout(10, 0));
            slot.setBackground(Color.WHITE);
            slot.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(isPlayerHost ? CANDY_PURPLE : PANEL_BORDER, 1),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            left.setOpaque(false);
            left.add(new UserAvatarIcon(pName, 26));
            JLabel nameLbl = new JLabel(pName + (pName.equals(myUsername) ? " (You)" : ""));
            nameLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
            nameLbl.setForeground(TEXT);
            left.add(nameLbl);
            slot.add(left, BorderLayout.WEST);

            if (isPlayerHost) {
                JLabel hostBadge = new JLabel("👑 HOST");
                hostBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
                hostBadge.setForeground(CANDY_ORANGE);
                slot.add(hostBadge, BorderLayout.EAST);
            } else {
                JLabel readyBadge = new JLabel("● READY");
                readyBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
                readyBadge.setForeground(CANDY_GREEN);
                slot.add(readyBadge, BorderLayout.EAST);
            }
            roomPlayerSlotsContainer.add(slot);
        }

        // Open slots
        for (int i = curCount; i < 6; i++) {
            JPanel slot = new JPanel(new BorderLayout());
            slot.setOpaque(false);
            slot.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createDashedBorder(PANEL_BORDER, 2, 2),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));
            JLabel openLbl = new JLabel("○ Open Slot (Waiting for players...)");
            openLbl.setFont(BODY_FONT);
            openLbl.setForeground(MUTED);
            slot.add(openLbl, BorderLayout.WEST);
            roomPlayerSlotsContainer.add(slot);
        }

        startRoomButton.setVisible(isHost);
        startRoomButton.setEnabled(isHost && curCount >= 2);
        roomWaitingStatusMsg.setVisible(!isHost);

        roomPlayerSlotsContainer.revalidate();
        roomPlayerSlotsContainer.repaint();
    }

    private void copyRoomIdToClipboard() {
        if (currentRoomId != null) {
            java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(currentRoomId);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
            JOptionPane.showMessageDialog(this, "Room ID copied to clipboard: " + currentRoomId, "Copied!", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ------------------------------------------------------------------
    // 11. GAME SCREEN (6-POSITION STAR LAYOUT AROUND CENTRAL BOARD)
    // ------------------------------------------------------------------

    private JPanel buildGamePanel() {
        JPanel root = basePanel();

        // Initialize 6 fixed player slot containers
        for (int i = 0; i < 6; i++) {
            playerSlots[i] = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            playerSlots[i].setOpaque(false);
        }

        // 1. NORTH: Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));

        hudBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        hudBadgeLabel.setForeground(CANDY_PURPLE);
        topBar.add(hudBadgeLabel, BorderLayout.WEST);

        gameTimeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        gameTimeLabel.setForeground(TEXT);
        topBar.add(gameTimeLabel, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // 2. WEST: Player List column (~215px)
        JPanel westPanel = new JPanel();
        westPanel.setOpaque(false);
        westPanel.setLayout(new BoxLayout(westPanel, BoxLayout.Y_AXIS));
        westPanel.setPreferredSize(new Dimension(215, 540));
        westPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));

        JPanel westHeader = new JPanel(new BorderLayout());
        westHeader.setOpaque(false);
        westHeader.setBorder(BorderFactory.createEmptyBorder(2, 4, 8, 4));
        JLabel playersTitle = new JLabel("👥 PLAYERS");
        playersTitle.setFont(SECTION_FONT);
        playersTitle.setForeground(CANDY_PURPLE);
        westHeader.add(playersTitle, BorderLayout.WEST);
        westPanel.add(westHeader);

        JPanel playerListContainer = new JPanel();
        playerListContainer.setOpaque(false);
        playerListContainer.setLayout(new BoxLayout(playerListContainer, BoxLayout.Y_AXIS));

        for (int i = 0; i < 6; i++) {
            playerListContainer.add(playerSlots[i]);
            if (i < 5) {
                playerListContainer.add(Box.createVerticalStrut(6));
            }
        }
        westPanel.add(playerListContainer);

        root.add(westPanel, BorderLayout.WEST);

        // 3. CENTER: BoardPanel (Unobstructed central focus on porcelain white & warm candy cream)
        boardPanel.setBackground(BG);
        boardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 2),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)
        ));
        boardPanel.setMoveListener((fromRow, fromCol, toRow, toCol) -> {
            if (!isGameActive) return;

            if (isAiMode) {
                handleAiGamePlayerMove(fromRow, fromCol, toRow, toCol);
            } else {
                if (currentRoomId != null && client != null) {
                    client.send("MOVE", currentRoomId,
                            String.valueOf(fromRow), String.valueOf(fromCol),
                            String.valueOf(toRow), String.valueOf(toCol));
                }
            }
        });
        root.add(boardPanel, BorderLayout.CENTER);

        // 4. EAST: Turn Info + Match Stats + Quick Emotes (~215px)
        JPanel eastPanel = new JPanel();
        eastPanel.setOpaque(false);
        eastPanel.setLayout(new BoxLayout(eastPanel, BoxLayout.Y_AXIS));
        eastPanel.setPreferredSize(new Dimension(215, 540));
        eastPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 10));

        // Active Turn Card
        JPanel turnCard = new JPanel();
        turnCard.setLayout(new BoxLayout(turnCard, BoxLayout.Y_AXIS));
        turnCard.setBackground(PANEL);
        turnCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        turnCard.setMaximumSize(new Dimension(210, 160));
        turnCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel turnHeader = new JLabel("ACTIVE TURN");
        turnHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        turnHeader.setForeground(MUTED);
        turnHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnBadgeLabel.setOpaque(true);
        eastTurnBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        eastTurnBadgeLabel.setBackground(CANDY_YELLOW);
        eastTurnBadgeLabel.setForeground(new Color(0x7A4B00));
        eastTurnBadgeLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        eastTurnBadgeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnPlayerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        eastTurnPlayerLabel.setForeground(TEXT);
        eastTurnPlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnTimerLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        eastTurnTimerLabel.setForeground(CANDY_GREEN);
        eastTurnTimerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel timerNote = new JLabel("30s Turn Countdown");
        timerNote.setFont(new Font("SansSerif", Font.PLAIN, 10));
        timerNote.setForeground(MUTED);
        timerNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnCard.add(turnHeader);
        turnCard.add(Box.createVerticalStrut(4));
        turnCard.add(eastTurnBadgeLabel);
        turnCard.add(Box.createVerticalStrut(4));
        turnCard.add(eastTurnPlayerLabel);
        turnCard.add(Box.createVerticalStrut(6));
        turnCard.add(eastTurnTimerLabel);
        turnCard.add(Box.createVerticalStrut(2));
        turnCard.add(timerNote);

        eastPanel.add(turnCard);
        eastPanel.add(Box.createVerticalStrut(8));

        // Match Stats Card
        JPanel statsCard = new JPanel();
        statsCard.setLayout(new BoxLayout(statsCard, BoxLayout.Y_AXIS));
        statsCard.setBackground(PANEL);
        statsCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        statsCard.setMaximumSize(new Dimension(210, 140));
        statsCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel statsHeader = new JLabel("MATCH STATS");
        statsHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        statsHeader.setForeground(MUTED);
        statsHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastMatchTimeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        eastMatchTimeLabel.setForeground(TEXT);
        eastMatchTimeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastMoveCountLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        eastMoveCountLabel.setForeground(TEXT);
        eastMoveCountLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastStatusNoticeLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        eastStatusNoticeLabel.setForeground(CANDY_PURPLE);
        eastStatusNoticeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        statsCard.add(statsHeader);
        statsCard.add(Box.createVerticalStrut(6));
        statsCard.add(eastMatchTimeLabel);
        statsCard.add(Box.createVerticalStrut(4));
        statsCard.add(eastMoveCountLabel);
        statsCard.add(Box.createVerticalStrut(6));
        statsCard.add(eastStatusNoticeLabel);

        eastPanel.add(statsCard);
        eastPanel.add(Box.createVerticalStrut(8));

        // Quick Emotes & Chat Card
        JPanel chatCard = new JPanel();
        chatCard.setLayout(new BoxLayout(chatCard, BoxLayout.Y_AXIS));
        chatCard.setBackground(PANEL);
        chatCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 8, 10, 8)
        ));
        chatCard.setMaximumSize(new Dimension(210, 130));
        chatCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel chatHeader = new JLabel("QUICK EMOTES");
        chatHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        chatHeader.setForeground(MUTED);
        chatHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel emotesRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 2));
        emotesRow.setOpaque(false);
        String[] emotes = {"👏", "🔥", "🎉", "🤔", "👋"};
        for (String em : emotes) {
            JButton emBtn = new JButton(em);
            emBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 15));
            emBtn.setMargin(new Insets(1, 3, 1, 3));
            emBtn.setFocusPainted(false);
            emBtn.setContentAreaFilled(false);
            emBtn.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1));
            emBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            emBtn.addActionListener(e -> sendQuickEmote(em));
            emotesRow.add(emBtn);
        }

        JButton openChatBtn = createGameButton("💬 CHAT ROOM", CANDY_PINK, PINK_HOVER, 180, 32);
        openChatBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        openChatBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        openChatBtn.addActionListener(e -> showChatDialog());

        chatCard.add(chatHeader);
        chatCard.add(Box.createVerticalStrut(4));
        chatCard.add(emotesRow);
        chatCard.add(Box.createVerticalStrut(6));
        chatCard.add(openChatBtn);

        eastPanel.add(chatCard);

        root.add(eastPanel, BorderLayout.EAST);

        // 5. SOUTH: Controls Bar
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setOpaque(false);
        southPanel.setBorder(BorderFactory.createEmptyBorder(6, 16, 8, 16));

        JPanel buttonsBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttonsBar.setOpaque(false);

        JButton hintBtn = createGameButton("💡 HINT", CANDY_YELLOW, YELLOW_HOVER, 120, 40);
        hintBtn.addActionListener(e -> onHintClicked());

        JButton chatBtn = createGameButton("💬 CHAT", CANDY_PINK, PINK_HOVER, 120, 40);
        chatBtn.addActionListener(e -> showChatDialog());

        JButton pauseBtn = createGameButton("⏸ PAUSE", CANDY_PURPLE, PURPLE_HOVER, 120, 40);
        pauseBtn.addActionListener(e -> onPauseClicked());

        JButton resetBtn = createGameButton("🔄 RESET", CANDY_ORANGE, ORANGE_HOVER, 120, 40);
        resetBtn.addActionListener(e -> onResetClicked());

        JButton leaveButton = createGameButton("🚪 EXIT GAME", CANDY_RED, RED_HOVER, 140, 40);
        leaveButton.addActionListener(e -> handlePlayerVoluntaryExit());

        buttonsBar.add(hintBtn);
        buttonsBar.add(chatBtn);
        buttonsBar.add(pauseBtn);
        buttonsBar.add(resetBtn);
        buttonsBar.add(leaveButton);

        southPanel.add(buttonsBar, BorderLayout.CENTER);
        southPanel.add(createSettingsGearButton(), BorderLayout.EAST);

        root.add(southPanel, BorderLayout.SOUTH);

        return root;
    }

    // ------------------------------------------------------------------
    // Button & Action Handlers
    // ------------------------------------------------------------------

    private void onConnectClicked() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            connectStatusBadge.setText("● Connection Failed: Invalid port number");
            connectStatusBadge.setForeground(CANDY_RED);
            setStatus("Invalid port number.");
            return;
        }

        lastHost = host;
        lastPort = port;
        connectStatusBadge.setText("● Connecting to " + host + ":" + port + "...");
        connectStatusBadge.setForeground(CANDY_ORANGE);

        connectSocketAsync(host, port, () -> {
            connectStatusBadge.setText("● Connected to " + host + ":" + port);
            connectStatusBadge.setForeground(CANDY_GREEN);
            setStatus("Connected to server successfully.");
            updateSettingsStatus();
            updateLobbyHeader();
        }, error -> {
            connectStatusBadge.setText("● Connection Failed: " + error);
            connectStatusBadge.setForeground(CANDY_RED);
            setStatus("Could not connect: " + error);
        });
    }

    private void connectSocketAsync(String host, int port, Runnable onSuccess, java.util.function.Consumer<String> onError) {
        if (client != null && client.isConnected()) {
            if (onSuccess != null) {
                SwingUtilities.invokeLater(onSuccess);
            }
            return;
        }

        new Thread(() -> {
            try {
                if (client != null) {
                    client.disconnect();
                }
                client = new GameClient(host, port);
                client.setListener(ChineseCheckersClient.this);
                client.connect();
                lastHost = host;
                lastPort = port;
                SwingUtilities.invokeLater(() -> {
                    updateSettingsStatus();
                    updateLobbyHeader();
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                });
            } catch (Exception e) {
                String friendly = getFriendlyNetworkError(e, host, port);
                SwingUtilities.invokeLater(() -> {
                    updateSettingsStatus();
                    updateLobbyHeader();
                    if (onError != null) {
                        onError.accept(friendly);
                    }
                });
            }
        }, "client-socket-connect").start();
    }

    private void connectSocketAsync(String host, int port, Runnable onSuccess) {
        connectSocketAsync(host, port, onSuccess, null);
    }

    private void connectSocket(String host, int port, Runnable onSuccess) {
        connectSocketAsync(host, port, onSuccess, null);
    }

    private String getFriendlyNetworkError(Exception e, String host, int port) {
        if (e instanceof java.net.UnknownHostException) {
            return "Unknown host: " + host;
        } else if (e instanceof java.net.ConnectException) {
            return "Server unavailable at " + host + ":" + port;
        } else if (e instanceof java.net.SocketTimeoutException) {
            return "Connection timed out at " + host + ":" + port;
        } else {
            return (e.getMessage() != null && !e.getMessage().isBlank()) ? e.getMessage() : "Connection failed";
        }
    }

    private void ensureConnectedThen(Runnable action) {
        if (client != null && client.isConnected()) {
            action.run();
            return;
        }
        connectSocketAsync(lastHost, lastPort, action, error -> {
            setStatus("Could not connect: " + error);
        });
    }

    private void onLoginClicked() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            lastHost = host;
            lastPort = port;
        } catch (NumberFormatException ignored) {}

        String user = (!connectUserField.getText().trim().isEmpty())
                ? connectUserField.getText().trim()
                : loginUserField.getText().trim();
        String pass = (connectPassField.getPassword().length > 0)
                ? new String(connectPassField.getPassword())
                : new String(loginPassField.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            setStatus("Please enter username and password.");
            loginErrorLabel.setText("Please enter username and password.");
            return;
        }

        loginErrorLabel.setText("Logging in...");
        connectStatusBadge.setText("● Connecting & Logging in...");
        connectStatusBadge.setForeground(CANDY_ORANGE);

        connectSocketAsync(lastHost, lastPort, () -> {
            connectStatusBadge.setText("● Connected");
            connectStatusBadge.setForeground(CANDY_GREEN);
            client.send("LOGIN", user, pass);
        }, error -> {
            connectStatusBadge.setText("● Connection Failed: " + error);
            connectStatusBadge.setForeground(CANDY_RED);
            loginErrorLabel.setText("Server connection failed: " + error);
            setStatus("Could not connect: " + error);
        });
    }

    private void onRegisterClicked() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            lastHost = host;
            lastPort = port;
        } catch (NumberFormatException ignored) {}

        String user = regUserField.getText().trim();
        String pass = new String(regPassField.getPassword());
        String confirm = new String(regConfirmPassField.getPassword());

        if (user.isEmpty()) {
            regErrorLabel.setText("Username cannot be empty.");
            return;
        }
        if (!server.authentication.AuthManager.isValidUsername(user)) {
            regErrorLabel.setText("Username must be 3-20 characters (letters, numbers, _ only).");
            return;
        }
        if (pass.isEmpty()) {
            regErrorLabel.setText("Password cannot be empty.");
            return;
        }
        if (pass.length() < 4) {
            regErrorLabel.setText("Password must be at least 4 characters.");
            return;
        }
        if (pass.contains("|")) {
            regErrorLabel.setText("Password cannot contain '|'.");
            return;
        }
        if (!pass.equals(confirm)) {
            regErrorLabel.setText("Passwords do not match.");
            return;
        }

        regErrorLabel.setText("Connecting & Registering...");
        connectSocketAsync(lastHost, lastPort, () -> {
            client.send("REGISTER", user, pass);
        }, error -> {
            regErrorLabel.setText("Server connection failed: " + error);
            setStatus("Could not connect: " + error);
        });
    }

    private void onCreateRoomClicked() {
        String roomName = createRoomNameField.getText().trim();
        if (roomName.isEmpty()) {
            roomName = (myUsername != null ? myUsername + "'s Room" : "Battle Room");
        }
        if (roomName.contains("|") || roomName.contains(";")) {
            setStatus("Room name contains invalid characters.");
            JOptionPane.showMessageDialog(this, "Room name cannot contain '|' or ';'", "Invalid Room Name", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int maxP = (Integer) maxPlayersBox.getSelectedItem();
        client.send("CREATE_ROOM", "CHINESE_CHECKERS", String.valueOf(maxP), roomName);
    }

    private void onJoinRoomClicked() {
        String roomId = joinRoomField.getText().trim().toUpperCase();
        if (!roomId.isEmpty()) {
            client.send("JOIN_ROOM", roomId);
        } else {
            setStatus("Please enter a Room ID.");
        }
    }

    private void onJoinSelectedRoomClicked() {
        model.RoomInfo selected = availableRoomsList.getSelectedValue();
        if (selected != null) {
            client.send("JOIN_ROOM", selected.getRoomId());
        } else {
            setStatus("Please select a room from the list.");
        }
    }

    // ------------------------------------------------------------------
    // ServerListener Network Callbacks
    // ------------------------------------------------------------------

    @Override
    public void onServerMessage(String rawMessage) {
        SwingUtilities.invokeLater(() -> handleMessage(rawMessage));
    }

    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(this::handleDisconnected);
    }

    private void handleDisconnected() {
        updateSettingsStatus();

        if (sessionId == null || lastHost == null) {
            setStatus("Disconnected from server.");
            return;
        }

        setStatus("Connection lost. Reconnecting in background...");
        reconnectAttempt = 0;
        startReconnectTimer();
    }

    private void startReconnectTimer() {
        if (reconnectTimer != null) {
            reconnectTimer.stop();
        }

        reconnectTimer = new javax.swing.Timer(2000, e -> attemptReconnect());
        reconnectTimer.setInitialDelay(500);
        reconnectTimer.start();
    }

    private void attemptReconnect() {
        reconnectAttempt++;

        if (reconnectAttempt > MAX_RECONNECT_ATTEMPTS) {
            reconnectTimer.stop();
            setStatus("Could not reconnect to server. Return to Main Menu.");
            resetSessionState();
            updateSettingsStatus();
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
            return;
        }

        setStatus("Reconnecting... (attempt " + reconnectAttempt + "/" + MAX_RECONNECT_ATTEMPTS + ")");
        connectSocket(lastHost, lastPort, () -> client.send("RESUME", sessionId));
    }

    private void resetSessionState() {
        sessionId = null;
        myUsername = null;
        currentRoomId = null;
    }

    // ------------------------------------------------------------------
    // Protocol Parsing
    // ------------------------------------------------------------------

    private void handleMessage(String raw) {
        String[] parts = raw.split("\\|", -1);
        String command = parts[0];

        switch (command) {
            case "CONNECTED":
                updateSettingsStatus();
                break;

            case "REGISTER_SUCCESS":
                setStatus("Registered successfully! You can now log in.");
                regErrorLabel.setText(" ");
                JOptionPane.showMessageDialog(this, "Registration successful! Please log in.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loginUserField.setText(regUserField.getText().trim());
                loginPassField.setText("");
                cardLayout.show(cards, LOGIN);
                break;

            case "REGISTER_FAILED":
                String regErr = arg(parts, 1);
                setStatus("Registration failed: " + regErr);
                regErrorLabel.setText(regErr.isEmpty() ? "Registration failed. Please try again." : regErr);
                break;

            case "LOGIN_SUCCESS":
                sessionId = arg(parts, 1);
                myUsername = arg(parts, 2);
                loginErrorLabel.setText(" ");
                updateLobbyHeader();
                updateSettingsStatus();
                setStatus("Logged in as " + myUsername);

                if (authReturnScreen.equals(SETTINGS)) {
                    cardLayout.show(cards, SETTINGS);
                } else {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    cardLayout.show(cards, LOBBY);
                }
                break;

            case "LOGIN_FAILED":
                String loginErr = arg(parts, 1);
                setStatus("Login failed: " + loginErr);
                loginErrorLabel.setText(loginErr.isEmpty() ? "Invalid username or password." : loginErr);
                break;

            case "LOGOUT_SUCCESS":
                resetSessionState();
                updateSettingsStatus();
                cleanupActiveGame();
                setStatus("Logged out.");
                cardLayout.show(cards, MAIN_MENU);
                break;

            case "RESUME_SUCCESS":
                onResumeSuccess(parts);
                break;

            case "RESUME_FAILED":
                setStatus("Reconnect in progress, waiting for session...");
                break;

            case "ROOMS_LIST":
                onRoomsList(arg(parts, 1));
                break;

            case "LOBBY":
            case "LOBBY_UPDATE":
                updateOnlinePlayers(arg(parts, 1));
                break;

            case "CREATE_ROOM_SUCCESS":
                currentRoomId = arg(parts, 1);
                if (parts.length > 2 && !arg(parts, 2).isEmpty()) {
                    currentRoomName = arg(parts, 2);
                } else {
                    currentRoomName = myUsername + "'s Room";
                }
                isHost = true;
                currentRoomPlayers = new ArrayList<>(List.of(myUsername));
                setStatus("Room created: " + currentRoomId);
                showRoomScreen();
                break;

            case "CREATE_ROOM_FAILED":
                String createErr = arg(parts, 1);
                setStatus("Could not create room: " + createErr);
                JOptionPane.showMessageDialog(this, "Could not create room: " + (createErr.isEmpty() ? "Unknown error" : createErr), "Create Room Error", JOptionPane.ERROR_MESSAGE);
                break;

            case "JOIN_ROOM_SUCCESS":
                currentRoomId = arg(parts, 1);
                if (parts.length > 2 && !arg(parts, 2).isEmpty()) {
                    currentRoomName = arg(parts, 2);
                }
                isHost = false;
                setStatus("Joined room: " + currentRoomId);
                showRoomScreen();
                break;

            case "JOIN_ROOM_FAILED":
                String joinErr = arg(parts, 1);
                setStatus("Could not join room: " + joinErr);
                JOptionPane.showMessageDialog(this, "Could not join room: " + (joinErr.isEmpty() ? "Room not found or already full" : joinErr), "Join Room Error", JOptionPane.ERROR_MESSAGE);
                break;

            case "LEAVE_ROOM_SUCCESS":
                cleanupActiveGame();
                currentRoomId = null;
                currentRoomName = null;
                setStatus("Left the room.");
                client.send("LIST_ROOMS");
                cardLayout.show(cards, LOBBY);
                break;

            case "LEAVE_ROOM_FAILED":
                setStatus("Could not leave room: " + arg(parts, 1));
                break;

            case "ROOM_UPDATE":
                onRoomUpdate(parts);
                break;

            case "START_ROOM_FAILED":
                setStatus("Could not start game: " + arg(parts, 1));
                break;

            case "GAME_STARTED":
                if (arg(parts, 1).equals(currentRoomId)) {
                    cleanupActiveGame();
                    isAiMode = false;
                    isGameActive = true;
                    gameStartTimeMillis = System.currentTimeMillis();
                    totalMovesInGame = 0;
                    updateEastTimerDisplay();

                    setStatus("Game started!");
                    hudBadgeLabel.setText("[MULTIPLAYER ROOM: " + currentRoomId + "]");
                    boardPanel.clearLastMove();
                    boardPanel.setInteractive(true);
                    boardPanel.setPlayers(currentRoomPlayers);
                    boardPanel.setMyUsername(myUsername);

                    String firstPlayer = currentRoomPlayers.isEmpty() ? myUsername : currentRoomPlayers.get(0);
                    updateSixPlayerSlots(currentRoomPlayers, firstPlayer);

                    startTotalGameTimer();
                    cardLayout.show(cards, GAME);
                    client.send("GAME_STATE", currentRoomId);
                }
                break;

            case "GAME_STATE":
                onGameState(parts);
                break;

            case "TURN_TIMEOUT":
                if (!isAiMode && arg(parts, 1).equals(currentRoomId)) {
                    String timedOut = arg(parts, 2);
                    String next = arg(parts, 3);
                    setStatus("Turn timed out for " + timedOut + ". Turn passed to " + next);

                    for (int slot = 0; slot < 6; slot++) {
                        JPanel slotPanel = playerSlots[slot];
                        if (slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                            PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                            if (card.playerName.equals(timedOut)) {
                                card.statusLabel.setText("⏰ TIME'S UP!");
                                card.statusLabel.setForeground(DANGER);
                                card.timerLabel.setText("00s");
                            }
                        }
                    }
                }
                break;

            case "TURN_CHANGED":
                if (!isAiMode && arg(parts, 1).equals(currentRoomId)) {
                    String current = arg(parts, 2);
                    totalMovesInGame++;
                    updateMultiplayerTurnHud(current);
                    boardPanel.updateState(lastBoardState, current);

                    // Reset 30s timer on turn change for multiplayer
                    resetAndStartTurnTimer(current);
                    updatePlayerCardHighlight(current);
                }
                break;

            case "GAME_FINISHED":
                if (!isAiMode && arg(parts, 1).equals(currentRoomId)) {
                    String winner = arg(parts, 2);
                    String reason = (parts.length > 3) ? parts[3] : "NORMAL";
                    String detail = (parts.length > 4) ? parts[4] : "";
                    long duration = System.currentTimeMillis() - gameStartTimeMillis;
                    cleanupActiveGame();
                    setStatus("Game finished! Winner: " + winner);

                    boolean won = winner.equals(myUsername);
                    String msg;
                    if ("EXIT".equalsIgnoreCase(reason)) {
                        String leaver = detail.isEmpty() ? "Player" : detail;
                        msg = won ? "🏆 YOU WON!\n\n" + leaver + " left the game."
                                  : "YOU LOST\n\nPlayer left the game.";
                    } else {
                        msg = won ? "🏆 YOU WON!\n\nAll 10 pieces reached the target."
                                  : "YOU LOST\n\n" + winner + " reached the target.";
                    }
                    showGameOverDialog(won, msg, duration);
                }
                break;

            case "MOVE_FAILED":
                setStatus("Move rejected: " + arg(parts, 1));
                break;

            case "END_TURN_FAILED":
                setStatus("Could not end turn: " + arg(parts, 1));
                break;

            case "SERVER":
                setStatus("Server: " + arg(parts, 1));
                break;

            case "ERROR":
                setStatus("Error: " + arg(parts, 1));
                break;

            case "PONG":
                break;

            default:
                setStatus(raw);
        }
    }

    private void onRoomsList(String payload) {
        availableRoomsModel.clear();
        if (payload == null || payload.isBlank()) {
            return;
        }
        String[] roomTokens = payload.split("#", -1);
        for (String token : roomTokens) {
            model.RoomInfo info = model.RoomInfo.parse(token);
            if (info != null) {
                availableRoomsModel.addElement(info);
            }
        }
    }

    private void onRoomUpdate(String[] parts) {
        String roomId = arg(parts, 1);
        if (!roomId.equals(currentRoomId)) {
            return;
        }

        String status = arg(parts, 2);
        List<String> players = csv(arg(parts, 3));
        currentRoomPlayers = players;

        roomStatusLabel.setText("Status: " + status);
        roomPlayersModel.clear();
        players.forEach(roomPlayersModel::addElement);

        startRoomButton.setEnabled(isHost && players.size() >= 2);
        updateRoomWaitingLobby();
    }

    private void onGameState(String[] parts) {
        String roomId = arg(parts, 1);
        if (!roomId.equals(currentRoomId)) {
            return;
        }

        String currentPlayer = arg(parts, 3);
        String boardRaw = arg(parts, 4);

        lastBoardState = BoardState.parse(boardRaw);

        updateMultiplayerTurnHud(currentPlayer);
        boardPanel.setPlayers(currentRoomPlayers);
        boardPanel.setMyUsername(myUsername);
        boardPanel.updateState(lastBoardState, currentPlayer);

        updateSixPlayerSlots(currentRoomPlayers, currentPlayer);
        if (!currentPlayer.equals(currentActivePlayerName)) {
            resetAndStartTurnTimer(currentPlayer);
        }
    }

    private void onResumeSuccess(String[] parts) {
        if (reconnectTimer != null) {
            reconnectTimer.stop();
        }

        sessionId = arg(parts, 1);
        myUsername = arg(parts, 2);
        updateSettingsStatus();

        setStatus("Reconnected as " + myUsername + ".");

        if (currentRoomId == null) {
            client.send("LOBBY");
            cardLayout.show(cards, LOBBY);
        } else {
            client.send("GAME_STATE", currentRoomId);
        }
    }

    private void updateOnlinePlayers(String playersCsv) {
        onlinePlayersModel.clear();
        for (String p : csv(playersCsv)) {
            onlinePlayersModel.addElement(p);
        }
    }

    private void showRoomScreen() {
        roomIdLabel.setText("Room ID: " + currentRoomId);
        roomPlayersModel.clear();
        if (myUsername != null && (currentRoomPlayers == null || currentRoomPlayers.isEmpty())) {
            currentRoomPlayers = new ArrayList<>(List.of(myUsername));
        }
        if (currentRoomPlayers != null) {
            currentRoomPlayers.forEach(roomPlayersModel::addElement);
        }
        updateRoomWaitingLobby();
        cardLayout.show(cards, ROOM);
    }

    // ------------------------------------------------------------------
    // Helpers & UI Styling
    // ------------------------------------------------------------------

    private void setStatus(String text) {
        statusBar.setText("  " + text);
    }

    private JPanel basePanel() {
        CandyWorldBackgroundPanel p = new CandyWorldBackgroundPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        return p;
    }

    private JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        return p;
    }

    private JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE_FONT);
        l.setForeground(TEXT);
        return l;
    }

    private JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BODY_FONT);
        l.setForeground(MUTED);
        return l;
    }

    private void styleLabel(JLabel l) {
        l.setFont(BODY_FONT);
        l.setForeground(TEXT);
    }

    private void styleTextField(JTextField tf) {
        tf.setFont(BODY_FONT);
        tf.setForeground(TEXT);
        tf.setBackground(PANEL);
        tf.setCaretColor(TEXT);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_LIGHT, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setFont(BUTTON_FONT);
        int lum = (int) (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue());
        boolean isBright = lum > 170 || bg.equals(CANDY_YELLOW) || bg.equals(SECONDARY_BTN);
        btn.setForeground(isBright ? TEXT : Color.WHITE);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private GridBagConstraints gbc() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    private static String arg(String[] parts, int index) {
        return index < parts.length ? parts[index] : "";
    }

    private static List<String> csv(String csv) {
        List<String> list = new ArrayList<>();
        if (csv == null || csv.isEmpty()) return list;
        for (String p : csv.split(",")) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty()) list.add(trimmed);
        }
        return list;
    }

    // ------------------------------------------------------------------
    // Main Entrypoint
    // ------------------------------------------------------------------

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            ChineseCheckersClient client = new ChineseCheckersClient();
            client.setVisible(true);
        });
    }
}
