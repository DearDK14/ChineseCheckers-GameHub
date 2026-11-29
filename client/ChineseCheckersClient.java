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
import java.util.UUID;
import java.util.prefs.Preferences;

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

    // 7 Core Natural Water UI Accent Colors (Rich, natural, vibrant aquatic palette)
    public static final Color CANDY_RED    = new Color(0xDC, 0x26, 0x26); // Sea Coral Red #DC2626
    public static final Color CANDY_ORANGE = new Color(0xEA, 0x58, 0x0C); // Reef Coral Amber #EA580C
    public static final Color CANDY_YELLOW = new Color(0xD9, 0x77, 0x06); // Sunlit Sand Gold #D97706
    public static final Color CANDY_GREEN  = new Color(0x05, 0x96, 0x69); // Coastal Seafoam Green #059669
    public static final Color CANDY_CYAN   = new Color(0x06, 0xB6, 0xD4); // Vibrant Lagoon Cyan #06B6D4
    public static final Color CANDY_PURPLE = new Color(0x02, 0x84, 0xC7); // Deep Ocean Azure Blue #0284C7
    public static final Color CANDY_PINK   = new Color(0x0D, 0x94, 0x88); // Tropical Marine Teal #0D9488

    // Compatibility aliases
    public static final Color RAINBOW_RED    = CANDY_RED;
    public static final Color RAINBOW_ORANGE = CANDY_ORANGE;
    public static final Color RAINBOW_YELLOW = CANDY_YELLOW;
    public static final Color RAINBOW_GREEN  = CANDY_GREEN;
    public static final Color RAINBOW_BLUE   = CANDY_CYAN;
    public static final Color RAINBOW_INDIGO = CANDY_PURPLE;
    public static final Color RAINBOW_VIOLET = CANDY_PINK;

    // Natural Water Hover Variants (shimmering clear water lightening)
    public static final Color RED_HOVER      = new Color(0xEF, 0x44, 0x44);
    public static final Color ORANGE_HOVER   = new Color(0xF9, 0x73, 0x16);
    public static final Color YELLOW_HOVER   = new Color(0xEA, 0x9A, 0x00);
    public static final Color GREEN_HOVER    = new Color(0x10, 0xB9, 0x81);
    public static final Color CYAN_HOVER     = new Color(0x22, 0xD3, 0xEE);
    public static final Color PURPLE_HOVER   = new Color(0x02, 0x9B, 0xEB);
    public static final Color PINK_HOVER     = new Color(0x14, 0xB8, 0xA6);

    // Compatibility hover aliases
    public static final Color BLUE_HOVER     = CYAN_HOVER;
    public static final Color INDIGO_HOVER   = PURPLE_HOVER;
    public static final Color VIOLET_HOVER   = PINK_HOVER;

    // Main Window Background Colors - Natural Water Theme
    private static final Color BG            = new Color(0xCE, 0xF2, 0xFE); // Sparkling Sunlit Water Surface #CEF2FE
    private static final Color BG_ALT        = new Color(0x78, 0xCF, 0xF4); // Clear Serene Lagoon Water #78CFF4
    private static final Color PANEL         = new Color(0xEE, 0xF9, 0xFE); // Soft Crystal Ice-Aqua #EEF9FE
    private static final Color PANEL_LIGHT   = new Color(0xE2, 0xF4, 0xFD); // Pale Lagoon Tint #E2F4FD
    private static final Color PANEL_BORDER  = new Color(0x38, 0xBD, 0xF8); // Ocean Water Border #38BDF8
    private static final Color TEXT          = new Color(0x0A, 0x25, 0x40); // Deep Abyssal Navy Text #0A2540
    private static final Color MUTED         = new Color(0x43, 0x64, 0x7E); // Slate Marine Muted Secondary Text

    // Semantic mappings
    private static final Color ACCENT        = CANDY_PURPLE;
    private static final Color ACCENT_DARK   = CANDY_PINK;
    private static final Color PRIMARY_BTN   = CANDY_PURPLE;
    private static final Color PRIMARY_BTN_HOVER = PURPLE_HOVER;
    private static final Color SECONDARY_BTN = new Color(0xFFFFFF);
    private static final Color SECONDARY_BTN_HOVER = new Color(0xF0, 0xF9, 0xFF);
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

    // Game Control button colors (Natural Water)
    public static final Color CTRL_UNDO      = CANDY_CYAN;   // #06B6D4 Lagoon Cyan
    public static final Color CTRL_HINT      = CANDY_YELLOW; // #D97706 Sunlit Sand Gold
    public static final Color CTRL_CHAT      = CANDY_PINK;   // #0D9488 Marine Teal
    public static final Color CTRL_PAUSE     = CANDY_PURPLE; // #0284C7 Deep Ocean Azure
    public static final Color CTRL_CONTINUE  = CANDY_GREEN;  // #059669 Seafoam Green
    public static final Color CTRL_RESET     = CANDY_ORANGE; // #EA580C Reef Coral Amber
    public static final Color CTRL_EXIT      = CANDY_RED;    // #DC2626 Sea Coral Red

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
    private static final String CREATE_ROOM = "create_room";
    private static final String JOIN_ROOM = "join_room";
    private static final String ROOM = "room";
    private static final String GAME = "game";

    private GameClient client;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JLabel statusBar = new JLabel(" ");

    // ---- Audio & UI Settings State ----
    private boolean soundFxEnabled = SoundEngine.isSfxEnabled();
    private boolean musicEnabled = SoundEngine.isMusicEnabled();
    private int audioVolume = SoundEngine.getVolume();
    private boolean animationsEnabled = true;

    // ---- Navigation State ----
    private int selectedPlayerCount = 2; // 2 players (1 Computer) by default
    private String selectedDifficulty = "MEDIUM";
    private String authReturnScreen = SETTINGS;
    private String connectReturnScreen = PLAY_MENU;
    private final JLabel aiDifficultySelectionLabel = new JLabel("Selected Difficulty: MEDIUM");
    private final JLabel configSummaryLabel = new JLabel("Selected: 1 Computer (2 Players) • MEDIUM", SwingConstants.CENTER);

    // ---- AI Game & Animation State ----
    private boolean isAiMode = false;
    private String aiDifficulty = "MEDIUM";
    private ChineseCheckersGame aiGame;
    private boolean isAiThinking = false;
    private final Timer aiThinkingDotsTimer;
    private int aiThinkingDotCount = 0;
    private Timer aiDelayTimer;

    // ---- Turn Timer & Game Time State ----
    private static final int TURN_TIME_LIMIT_SECONDS = 30;
    private int selectedTurnSeconds = TURN_TIME_LIMIT_SECONDS;
    private int activeTurnTimeLimitSeconds = TURN_TIME_LIMIT_SECONDS;
    private int turnSecondsRemaining = TURN_TIME_LIMIT_SECONDS;
    private Timer turnCountdownTimer;
    private long gameStartTimeMillis = 0;
    private Timer totalGameTimer;
    private boolean isGameActive = false;
    private boolean isGamePaused = false;
    private long pauseStartTimeMillis = 0;
    private String currentActivePlayerName = "";
    private String lastComputerChatReply = "";

    // ---- Game HUD Components ----
    private final JLabel hudBadgeLabel = new JLabel("COMPUTER MODE  •  MEDIUM");
    private final JLabel gameTimeLabel = new JLabel("MATCH TIME 00:00");

    // ---- East Panel HUD Components ----
    private final JLabel eastTurnBadgeLabel = new JLabel("★ YOUR TURN", SwingConstants.CENTER) {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(new Color(255, 255, 255, 110));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    };
    private final JLabel eastTurnPlayerLabel = new JLabel("Player 1", SwingConstants.CENTER);
    private final JLabel eastTurnTimerLabel = new JLabel("30s", SwingConstants.CENTER);
    private final JLabel eastMatchTimeLabel = new JLabel("⏱ 00:00");
    private final JLabel eastMoveCountLabel = new JLabel("♟ Moves: 0");
    private final JLabel eastStatusNoticeLabel = new JLabel("Tap piece to move");
    private int totalMovesInGame = 0;

    // ---- 6 Player Positions Around the Board ----
    // 0=P1 (Top), 1=P2 (Top-Right), 2=P3 (Bottom-Right), 3=P4 (Bottom), 4=P5 (Bottom-Left), 5=P6 (Top-Left)
    private final JPanel[] playerSlots = new JPanel[6];
    private final JPanel playerListContainer = new JPanel();

    // ---- In-Match Chat & Messaging ----
    private final StringBuilder currentChatLog = new StringBuilder();
    private JTextArea activeChatHistoryArea = null;

    // ---- Settings Status Labels ----
    private final JLabel settingsAccountLabel = new JLabel("Account: Guest (Not Logged In)");
    private final JLabel settingsServerLabel = new JLabel("Server: Disconnected");
    private final JButton settingsLogoutButton = createGameButton("LOG OUT", DANGER, RED_HOVER, 280, 44);

    // ---- Home Screen Header Badges ----
    private final JLabel homeServerStatusBadge = new JLabel("● OFFLINE");
    private final JPanel homeAccountPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

    // ---- Connect Screen Components ----
    private final JTextField hostField = new JTextField("localhost", 12);
    private final JTextField portField = new JTextField("6000", 5);
    private final JTextField connectUserField = new JTextField(12);
    private final JPasswordField connectPassField = new JPasswordField(12);
    private final JLabel connectStatusBadge = new JLabel("● Disconnected");

    // ---- Login Screen Components ----
    private final JTextField loginUserField = new JTextField(14);
    private final JPasswordField loginPassField = new JPasswordField(14);
    private final JLabel loginErrorLabel = new JLabel(" ");
    private JButton loginPanelSubmitBtn;

    // ---- Register Screen Components ----
    private static final String[] SECURITY_QUESTIONS = {
        "What is your favorite game?",
        "What was the name of your first pet?",
        "What city were you born in?",
        "What is your favorite food?",
        "What is your childhood nickname?",
        "Custom question..."
    };
    private final JTextField regUserField = new JTextField(14);
    private final JPasswordField regPassField = new JPasswordField(14);
    private final JPasswordField regConfirmPassField = new JPasswordField(14);
    private final JComboBox<String> regQuestionBox = new JComboBox<>(SECURITY_QUESTIONS);
    private final JTextField regCustomQuestionField = new JTextField(14);
    private final JTextField regAnswerField = new JTextField(14);
    private final JLabel regErrorLabel = new JLabel(" ");
    private JButton regPanelSubmitBtn;
    private java.util.function.Consumer<String[]> activeRecoveryHandler;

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
    private final JLabel createPlayerIdLabel = new JLabel("👤 Guest");
    private final JLabel joinPlayerIdLabel = new JLabel("👤 Guest");
    private final JLabel roomPlayerIdLabel = new JLabel("👤 Guest");

    // ---- Room Screen Components ----
    private String currentRoomName = "";
    private final JLabel roomIdLabel = new JLabel();
    private final JLabel roomNameHeadingLabel = new JLabel("ROOM: ");
    private final JLabel roomStatusLabel = new JLabel();
    private final JLabel roomCapacityLabel = new JLabel("Players: 1 / 6");
    private final JPanel roomPlayerSlotsContainer = new JPanel();
    private final JLabel roomWaitingStatusMsg = new JLabel("Waiting for host to start...");
    private final DefaultListModel<String> roomPlayersModel = new DefaultListModel<>();
    private final JButton startRoomButton = createGameButton("▶   PLAY GAME", CANDY_GREEN, GREEN_HOVER, 190, 42);

    // ---- Game Screen ----
    private final BoardPanel boardPanel = new BoardPanel();

    // ---- Reconnect State ----
    private String sessionId;
    private String lastHost = loadSavedServerHost();
    private int lastPort = loadSavedServerPort();
    private javax.swing.Timer reconnectTimer;
    private int reconnectAttempt;
    private static final int MAX_RECONNECT_ATTEMPTS = 8;

    // ---- Session State ----
    private String myUsername;
    private String currentGuestId = generateUniqueGuestId();
    private String currentRoomId;
    private boolean isHost;
    private List<String> currentRoomPlayers = new ArrayList<>();
    private BoardState lastBoardState = BoardState.parse(null);
    private String pendingGuestUsername;
    private String pendingGuestPassword;
    private JDialog activeIdDialog;
    private JLabel activeIdStatusLabel;
    private Runnable activeAuthResetUi;

    // ---- Player Match Stats & Leaderboard State ----
    private static final String PREF_AI_WINS = "ai_match_wins";
    private static final String PREF_AI_GAMES = "ai_match_games";
    private int aiMatchWins = loadIntStat(PREF_AI_WINS);
    private int aiMatchGames = loadIntStat(PREF_AI_GAMES);
    private int onlineMatchWins = 0;
    private int onlineMatchGames = 0;
    private int onlineElo = 1000;
    private int onlineXp = 0;
    private int onlineLevel = 1;
    private String onlineTier = "Silver";
    private String onlineAchievementsCsv = "Rookie Explorer";
    private final List<String[]> leaderboardRows = new ArrayList<>();
    private JPanel activeLeaderboardListPanel;
    private JLabel activeLeaderboardMyStatsLabel;
    private JLabel activeProfileStatsLabel;

    public ChineseCheckersClient() {
        super("Chinese Checkers");
        hostField.setText(lastHost);
        portField.setText(String.valueOf(lastPort));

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
        cards.add(buildCreateRoomPanel(), CREATE_ROOM);
        cards.add(buildJoinRoomPanel(), JOIN_ROOM);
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

        // Glass pane for button bubble bursts
        BubbleOverlay glassBubbles = new BubbleOverlay();
        setGlassPane(glassBubbles);
        glassBubbles.setVisible(true);

        // Global Keyboard Shortcuts (H Hint, P Pause, M Mute SFX/Music)
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(evt -> {
            if (evt.getID() != KeyEvent.KEY_PRESSED) {
                return false;
            }
            Component owner = evt.getComponent();
            if (owner instanceof javax.swing.text.JTextComponent) {
                return false;
            }
            int code = evt.getKeyCode();
            if (code == KeyEvent.VK_H && isGameActive) {
                onHintClicked();
                return true;
            }
            if (code == KeyEvent.VK_P && isGameActive) {
                onPauseClicked();
                return true;
            }
            if (code == KeyEvent.VK_M) {
                SoundEngine.configure(!SoundEngine.isSfxEnabled(), SoundEngine.isMusicEnabled(), SoundEngine.getVolume());
                setStatus(SoundEngine.isSfxEnabled() ? "Audio unmuted." : "Audio muted (M).");
                return true;
            }
            return false;
        });

        // Open directly on Main Menu (Splash screen removed per user request)
        cardLayout.show(cards, MAIN_MENU);
        testServerConnectionSilently();
    }

    // ------------------------------------------------------------------
    // Custom Visual Components & Settings Gear Button
    // ------------------------------------------------------------------

    public static final String AVATAR_BOY = "BOY";
    public static final String AVATAR_LADY = "LADY";
    private static final String DEFAULT_SERVER_HOST = "zephyr.proxy.rlwy.net";
    private static final int DEFAULT_SERVER_PORT = 55486;
    private static final String PREF_AVATAR_TYPE = "user_avatar_type";
    private static final String PREF_LAST_USERNAME = "last_username";
    private static final String PREF_SERVER_HOST = "cloud_server_host";
    private static final String PREF_SERVER_PORT = "cloud_server_port";
    private static String currentAvatarType = loadSavedAvatarType();
    private static final List<java.lang.ref.WeakReference<JComponent>> avatarComponents = new ArrayList<>();

    private static String loadSavedServerHost() {
        String prop = System.getProperty("gamehub.defaultHost");
        String fallback = (prop != null && !prop.isBlank()) ? prop.trim() : DEFAULT_SERVER_HOST;
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            String saved = prefs.get(PREF_SERVER_HOST, fallback);
            return (saved != null && !saved.isBlank()) ? saved.trim() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int loadSavedServerPort() {
        int fallback = DEFAULT_SERVER_PORT;
        String prop = System.getProperty("gamehub.defaultPort");
        if (prop != null && !prop.isBlank()) {
            try {
                int parsed = Integer.parseInt(prop.trim());
                if (parsed > 0 && parsed <= 65535) {
                    fallback = parsed;
                }
            } catch (NumberFormatException ignored) {}
        }
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            int saved = prefs.getInt(PREF_SERVER_PORT, fallback);
            return (saved > 0 && saved <= 65535) ? saved : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void saveServerEndpoint(String host, int port) {
        if (host == null || host.isBlank() || port <= 0 || port > 65535) {
            return;
        }
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            prefs.put(PREF_SERVER_HOST, host.trim());
            prefs.putInt(PREF_SERVER_PORT, port);
            prefs.flush();
        } catch (Exception ignored) {}
    }

    private static String loadLastUsername() {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            String saved = prefs.get(PREF_LAST_USERNAME, "");
            return saved != null ? saved.trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static void saveLastUsername(String username) {
        if (username == null || username.isBlank() || username.startsWith("Guest_")) {
            return;
        }
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            prefs.put(PREF_LAST_USERNAME, username.trim());
            prefs.flush();
        } catch (Exception ignored) {}
    }

    private void resetAuthButtons() {
        if (loginPanelSubmitBtn != null) {
            loginPanelSubmitBtn.setEnabled(true);
            loginPanelSubmitBtn.setText("👤   LOG IN");
        }
        if (regPanelSubmitBtn != null) {
            regPanelSubmitBtn.setEnabled(true);
            regPanelSubmitBtn.setText("📝   REGISTER ACCOUNT");
        }
        if (activeAuthResetUi != null) {
            activeAuthResetUi.run();
        }
    }

    private static int loadIntStat(String key) {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            return Math.max(0, prefs.getInt(key, 0));
        } catch (Exception e) {
            return 0;
        }
    }

    private void recordAiMatchOutcome(boolean humanWon) {
        aiMatchGames++;
        if (humanWon) {
            aiMatchWins++;
        }
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            prefs.putInt(PREF_AI_WINS, aiMatchWins);
            prefs.putInt(PREF_AI_GAMES, aiMatchGames);
            prefs.flush();
        } catch (Exception ignored) {}
        refreshStatsUiLabels();
    }

    private String formatMyStatsSummaryHtml() {
        int onlinePct = onlineMatchGames > 0 ? (int) Math.round((onlineMatchWins * 100.0) / onlineMatchGames) : 0;
        int onlineLosses = Math.max(0, onlineMatchGames - onlineMatchWins);
        int aiPct = aiMatchGames > 0 ? (int) Math.round((aiMatchWins * 100.0) / aiMatchGames) : 0;
        String onlineText = (myUsername != null && !myUsername.isBlank())
                ? String.format("<b>%dW-%dL</b> / %dG (%d%%) • %s (%d ELO • Lv.%d)",
                        onlineMatchWins, onlineLosses, onlineMatchGames, onlinePct,
                        onlineTier, onlineElo, onlineLevel)
                : "Sign in with a Player ID to track Online Ranks";
        String aiText = String.format("<b>%d</b> Wins / %d Games (%d%%)", aiMatchWins, aiMatchGames, aiPct);
        String achLine = (myUsername != null && !myUsername.isBlank())
                ? "<br><span style='color:#D97706;font-size:11px;'>Badges: " + onlineAchievementsCsv.replace(",", " • ") + "</span>"
                : "";
        return "<html><div style='text-align:center;'>"
                + "<span style='color:#0284C7;'>Online:</span>&nbsp;&nbsp;" + onlineText + "<br>"
                + "<span style='color:#059669;'>VS Computer:</span>&nbsp;&nbsp;" + aiText
                + achLine
                + "</div></html>";
    }

    private void refreshStatsUiLabels() {
        String html = formatMyStatsSummaryHtml();
        if (activeProfileStatsLabel != null) {
            activeProfileStatsLabel.setText(html);
        }
        if (activeLeaderboardMyStatsLabel != null) {
            activeLeaderboardMyStatsLabel.setText(html);
        }
    }

    private void refreshLeaderboardDialogUi() {
        refreshStatsUiLabels();
        if (activeLeaderboardListPanel == null) {
            return;
        }
        activeLeaderboardListPanel.removeAll();
        if (leaderboardRows.isEmpty()) {
            JPanel emptyBox = new JPanel(new GridBagLayout());
            emptyBox.setOpaque(false);
            JLabel emptyLbl = new JLabel(
                    (client != null && client.isConnected())
                            ? "No ranked online matches recorded yet. Finish an online game to appear here!"
                            : "Connect online (or sign in) to fetch the global Leaderboard.");
            emptyLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
            emptyLbl.setForeground(MUTED);
            emptyBox.add(emptyLbl);
            activeLeaderboardListPanel.add(emptyBox);
        } else {
            for (int i = 0; i < leaderboardRows.size(); i++) {
                String[] rowData = leaderboardRows.get(i);
                String uname = rowData[0];
                int wins = Integer.parseInt(rowData[1]);
                int games = Integer.parseInt(rowData[2]);
                String elo = rowData.length > 3 ? rowData[3] : "1000";
                String tier = rowData.length > 4 ? rowData[4] : "Silver";
                int pct = games > 0 ? (int) Math.round((wins * 100.0) / games) : 0;
                boolean isMe = uname.equals(myUsername);
                final int rank = i + 1;

                JPanel rowCard = new JPanel(new BorderLayout(10, 0)) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(isMe ? new Color(0xE0, 0xF2, 0xFE) : Color.WHITE);
                        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                        g2.setColor(isMe ? CANDY_PURPLE : new Color(0xBA, 0xE6, 0xFD));
                        g2.setStroke(new BasicStroke(isMe ? 1.8f : 1.1f));
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                        g2.dispose();
                    }
                };
                rowCard.setOpaque(false);
                rowCard.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
                rowCard.setMaximumSize(new Dimension(430, 44));
                rowCard.setPreferredSize(new Dimension(420, 44));

                String rankBadgeText = rank == 1 ? "#1 🏆" : ("#" + rank);
                JLabel rankLbl = new JLabel(rankBadgeText);
                rankLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
                rankLbl.setForeground(rank == 1 ? CANDY_ORANGE : (rank <= 3 ? CANDY_PURPLE : MUTED));
                rankLbl.setPreferredSize(new Dimension(54, 24));
                rowCard.add(rankLbl, BorderLayout.WEST);

                JLabel nameLbl = new JLabel("@" + uname + (isMe ? " (You)" : "") + "  [" + tier + "]");
                nameLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
                nameLbl.setForeground(isMe ? CANDY_PURPLE : TEXT);
                rowCard.add(nameLbl, BorderLayout.CENTER);

                JLabel statsLbl = new JLabel(String.format("%s ELO • %dW/%dG (%d%%)", elo, wins, games, pct));
                statsLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
                statsLbl.setForeground(CANDY_GREEN);
                rowCard.add(statsLbl, BorderLayout.EAST);

                activeLeaderboardListPanel.add(rowCard);
                activeLeaderboardListPanel.add(Box.createVerticalStrut(6));
            }
        }
        activeLeaderboardListPanel.revalidate();
        activeLeaderboardListPanel.repaint();
    }

    private void showLeaderboardDialog() {
        JDialog dialog = new JDialog(this, "Leaderboard & Match Stats", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(500, 540));
        card.setMaximumSize(new Dimension(520, 560));
        card.setBorder(BorderFactory.createEmptyBorder(20, 26, 18, 26));

        JLabel titleLbl = new JLabel("🏆   PLAYERS LEADERBOARD");
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 21));
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(10));

        JPanel summaryBox = new JPanel(new BorderLayout());
        summaryBox.setBackground(new Color(0xEE, 0xF9, 0xFE));
        summaryBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x7D, 0xD3, 0xFC), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        summaryBox.setMaximumSize(new Dimension(440, 56));
        summaryBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel myStatsLbl = new JLabel(formatMyStatsSummaryHtml(), SwingConstants.CENTER);
        myStatsLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        myStatsLbl.setForeground(TEXT);
        activeLeaderboardMyStatsLabel = myStatsLbl;
        summaryBox.add(myStatsLbl, BorderLayout.CENTER);
        card.add(summaryBox);

        card.add(Box.createVerticalStrut(12));

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        activeLeaderboardListPanel = listPanel;

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(440, 310));
        scroll.setMaximumSize(new Dimension(440, 320));
        scroll.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(scroll);

        card.add(Box.createVerticalStrut(12));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);

        JButton refreshBtn = createGameButton("🔄   REFRESH", CANDY_PURPLE, PURPLE_HOVER, 160, 40);
        refreshBtn.addActionListener(e -> {
            if (client != null && client.isConnected()) {
                client.send("LEADERBOARD");
                if (myUsername != null && !myUsername.isBlank()) {
                    client.send("GET_STATS");
                }
            } else {
                refreshLeaderboardDialogUi();
            }
        });

        JButton closeBtn = createGameButton("✕   CLOSE", CANDY_CYAN, CYAN_HOVER, 150, 40);
        closeBtn.addActionListener(e -> dialog.dispose());

        btnRow.add(refreshBtn);
        btnRow.add(closeBtn);
        card.add(btnRow);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                activeLeaderboardListPanel = null;
                activeLeaderboardMyStatsLabel = null;
            }
        });

        refreshLeaderboardDialogUi();
        if (client != null && client.isConnected()) {
            client.send("LEADERBOARD");
            if (myUsername != null && !myUsername.isBlank()) {
                client.send("GET_STATS");
            }
        }

        root.add(card);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private static String loadSavedAvatarType() {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            return prefs.get(PREF_AVATAR_TYPE, AVATAR_BOY);
        } catch (Exception e) {
            return AVATAR_BOY;
        }
    }

    private static void saveAvatarType(String type) {
        currentAvatarType = type;
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            prefs.put(PREF_AVATAR_TYPE, type);
            prefs.flush();
        } catch (Exception ignored) {}
        notifyAvatarChanged();
    }

    public static void registerAvatarComponent(JComponent c) {
        synchronized (avatarComponents) {
            avatarComponents.add(new java.lang.ref.WeakReference<>(c));
        }
    }

    public static void notifyAvatarChanged() {
        synchronized (avatarComponents) {
            avatarComponents.removeIf(ref -> {
                JComponent comp = ref.get();
                if (comp != null) {
                    comp.repaint();
                    return false;
                }
                return true;
            });
        }
    }

    public static void drawBoyAvatar(Graphics2D g2, int x, int y, int size) {
        AvatarRenderer.drawBoyAvatar(g2, x, y, size);
    }

    public static void drawLadyAvatar(Graphics2D g2, int x, int y, int size) {
        AvatarRenderer.drawLadyAvatar(g2, x, y, size);
    }

    public static void drawAvatar(Graphics2D g2, int x, int y, int size, String avatarType) {
        AvatarRenderer.drawAvatar(g2, x, y, size, avatarType);
    }

    public static class AvatarHeaderButton extends JButton {
        private boolean isHovered = false;

        public AvatarHeaderButton(Runnable onClick) {
            setPreferredSize(new Dimension(42, 42));
            setMaximumSize(new Dimension(42, 42));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setToolTipText("Player Profile & Avatar DP (Click to change)");

            registerAvatarComponent(this);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }
                @Override
                public void mousePressed(MouseEvent e) {
                    BubbleOverlay.spawnBubbles(AvatarHeaderButton.this, 12);
                }
            });

            if (onClick != null) {
                addActionListener(e -> onClick.run());
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight());
            int cx = (getWidth() - size) / 2;
            int cy = (getHeight() - size) / 2;

            drawAvatar(g2, cx + 2, cy + 2, size - 4, currentAvatarType);

            if (isHovered) {
                g2.setColor(new Color(255, 255, 255, 220));
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawOval(cx + 2, cy + 2, size - 5, size - 5);
            }

            g2.dispose();
        }
    }

    private static class UserAvatarIcon extends JPanel {
        private final String text;
        private final int size;
        private final String avatarType;

        public UserAvatarIcon(String username, int size) {
            this(username, size, null);
        }

        public UserAvatarIcon(String username, int size, String avatarType) {
            this.text = (username != null && !username.isBlank())
                    ? username.substring(0, 1).toUpperCase() : "?";
            this.size = size;
            this.avatarType = avatarType;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setOpaque(false);
            registerAvatarComponent(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            String type = (avatarType != null) ? avatarType : currentAvatarType;
            drawAvatar(g2, 0, 0, size, type);
            g2.dispose();
        }
    }

    private static class RoomCardRenderer extends JPanel implements ListCellRenderer<model.RoomInfo> {
        private final JLabel nameLabel = new JLabel();
        private final JLabel detailsLabel = new JLabel();
        private final JLabel statusPill = new JLabel();
        private final JLabel playersPill = new JLabel();

        public RoomCardRenderer() {
            setLayout(new BorderLayout(10, 2));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xBA, 0xE6, 0xFD)),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));

            JPanel left = new JPanel();
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            left.setOpaque(false);

            nameLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
            nameLabel.setForeground(TEXT);
            left.add(nameLabel);
            left.add(Box.createVerticalStrut(2));

            detailsLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            detailsLabel.setForeground(MUTED);
            left.add(detailsLabel);

            add(left, BorderLayout.CENTER);

            JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 4));
            badges.setOpaque(false);

            playersPill.setFont(new Font("SansSerif", Font.BOLD, 12));
            playersPill.setForeground(CANDY_PURPLE);

            statusPill.setFont(new Font("SansSerif", Font.BOLD, 11));

            badges.add(playersPill);
            badges.add(statusPill);
            add(badges, BorderLayout.EAST);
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
                setBackground(new Color(0xD4, 0xEF, 0xFC));
            } else {
                setBackground(index % 2 == 0 ? new Color(0xEE, 0xF9, 0xFE) : Color.WHITE);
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
                @Override
                public void mousePressed(MouseEvent e) {
                    BubbleOverlay.spawnBubbles(CircularGearButton.this, 12);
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

    public static class CircularIconButton extends JButton {
        private boolean isHovered = false;
        private final String iconText;
        private final Color accentColor;

        public CircularIconButton(int size, String iconText, String tooltip, Color accent, Color hoverAccent, Runnable action) {
            this.iconText = iconText;
            this.accentColor = accent;
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setToolTipText(tooltip);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }
                @Override
                public void mousePressed(MouseEvent e) {
                    BubbleOverlay.spawnBubbles(CircularIconButton.this, 12);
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
            g2.setColor(new Color(2, 44, 76, isHovered ? 40 : 25));
            g2.fillOval(cx - r + 1, cy - r + 2, r * 2, r * 2);

            // Circular background
            g2.setColor(isHovered ? accentColor : Color.WHITE);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            g2.setColor(accentColor);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            // Draw Icon
            Graphics2D gIcon = (Graphics2D) g2.create();
            gIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, (int) (size * 0.50)));
            FontMetrics fm = gIcon.getFontMetrics();
            int tx = cx - fm.stringWidth(iconText) / 2;
            int ty = cy + (fm.getAscent() - fm.getDescent()) / 2 - 1;

            gIcon.setColor(isHovered ? Color.WHITE : accentColor);
            gIcon.drawString(iconText, tx, ty);
            gIcon.dispose();

            g2.dispose();
        }
    }

    private AvatarHeaderButton createAvatarHeaderButton() {
        return new AvatarHeaderButton(this::showAvatarProfileDialog);
    }

    private JButton createSettingsGearButton() {
        return new CircularGearButton(40, this::showSettingsDialog);
    }

    private JButton createIdIconButton() {
        return new CircularIconButton(40, "👤", "Player ID & Login / Create ID", CANDY_PURPLE, PURPLE_HOVER, this::showIdLoginDialog);
    }

    private JPanel wrapWithGear(JPanel content) {
        CandyWorldBackgroundPanel wrapper = new CandyWorldBackgroundPanel(new BorderLayout());
        content.setOpaque(false);
        wrapper.add(content, BorderLayout.CENTER);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 0, 18));
        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);
        wrapper.add(topBar, BorderLayout.NORTH);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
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
                    BubbleOverlay.spawnBubbles(CandyPillButton.this, 14);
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

    public static class SelectableGameButton extends JButton {
        private boolean selected;
        private final Color selectedColor;
        private final Color selectedHoverColor;
        private final Color unselectedColor = new Color(0xEE, 0xF9, 0xFE);
        private final Color unselectedHover = new Color(0xDE, 0xF2, 0xFD);
        private final String baseLabel;

        public SelectableGameButton(String baseLabel, boolean selected, Color selectedColor, Color selectedHoverColor, int width, int height) {
            super(baseLabel);
            this.baseLabel = baseLabel;
            this.selected = selected;
            this.selectedColor = selectedColor;
            this.selectedHoverColor = selectedHoverColor;

            setFont(new Font("SansSerif", Font.BOLD, 14));
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            updateLabel();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    BubbleOverlay.spawnBubbles(SelectableGameButton.this, 10);
                }
            });
        }

        public void setSelectedState(boolean sel) {
            this.selected = sel;
            updateLabel();
            repaint();
        }

        public boolean isSelectedState() {
            return selected;
        }

        private void updateLabel() {
            setText((selected ? "●  " : "○  ") + baseLabel);
            setForeground(selected ? Color.WHITE : TEXT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean pressed = getModel().isPressed();
            boolean hover = getModel().isRollover();

            int w = getWidth();
            int h = getHeight();
            int arc = h;

            // Soft shadow
            g2.setColor(new Color(15, 23, 42, hover ? 35 : 20));
            g2.fillRoundRect(2, 3, w - 4, h - 3, arc, arc);

            Color currentBase = selected ? selectedColor : unselectedColor;
            Color currentHover = selected ? selectedHoverColor : unselectedHover;
            Color fill = pressed ? currentBase.darker() : (hover ? currentHover : currentBase);
            g2.setColor(fill);
            int btnH = pressed ? h : h - 2;
            g2.fillRoundRect(0, pressed ? 2 : 0, w, btnH, arc, arc);

            if (!selected) {
                g2.setColor(new Color(0x7D, 0xD3, 0xFC, 160));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(1, pressed ? 2 : 1, w - 2, btnH - 2, arc, arc);
            } else {
                g2.setPaint(new GradientPaint(0, pressed ? 2 : 0, new Color(255, 255, 255, hover ? 110 : 80),
                        0, (btnH / 2), new Color(255, 255, 255, 10)));
                g2.fillRoundRect(2, pressed ? 2 : 1, w - 4, btnH / 2, arc, arc);

                g2.setColor(new Color(255, 255, 255, hover ? 120 : 70));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(1, pressed ? 2 : 1, w - 2, btnH - 2, arc, arc);
            }

            g2.dispose();
            super.paintComponent(g);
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

            // 3D Oceanic Shadow layers
            g2.setColor(new Color(0x03, 0x36, 0x5C, 120));
            g2.drawString(title, tx + 1, ty + 4);
            g2.setColor(new Color(0x07, 0x59, 0x85));
            g2.drawString(title, tx, ty + 2);

            // Shimmering Deep Ocean to Vibrant Lagoon Cyan water gradient
            GradientPaint grad = new GradientPaint(
                    tx, ty - fm.getAscent(), new Color(0x02, 0x84, 0xC7),
                    tx, ty, new Color(0x06, 0xB6, 0xD4)
            );
            g2.setPaint(grad);
            g2.drawString(title, tx, ty);

            // Top water highlight
            g2.setColor(new Color(255, 255, 255, 140));
            g2.drawString(title, tx, ty - 1);

            // Subtitle
            Font subFont = new Font("SansSerif", Font.BOLD, 13);
            g2.setFont(subFont);
            FontMetrics sfm = g2.getFontMetrics();
            String sub = "★   JUMP  •  PLAN  •  CONQUER   ★";
            int stw = sfm.stringWidth(sub);
            int stx = cx - stw / 2;
            int sty = 68;

            g2.setColor(new Color(0x03, 0x36, 0x5C, 60));
            g2.drawString(sub, stx + 1, sty + 1);
            g2.setColor(new Color(0xEA, 0x58, 0x0C)); // Warm Reef Coral contrast
            g2.drawString(sub, stx, sty);

            g2.dispose();
        }
    }

    public static class HomeCenterStarBoard extends JPanel {
        private double angle = 0.0;
        private double glowTime = 0.0;
        private Timer animTimer;

        public HomeCenterStarBoard(int width, int height) {
            setPreferredSize(new Dimension(width, height));
            setMinimumSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
            setOpaque(false);

            animTimer = new Timer(35, e -> {
                angle = (angle + 0.009) % (Math.PI * 2);
                glowTime += 0.05;
                if (isShowing()) {
                    repaint();
                }
            });

            addHierarchyListener(e -> {
                if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                    if (isShowing()) {
                        if (!animTimer.isRunning()) animTimer.start();
                    } else {
                        if (animTimer.isRunning()) animTimer.stop();
                    }
                }
            });

            if (isShowing()) {
                animTimer.start();
            }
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

            int bw = Math.min(w - 12, 380);
            int bh = Math.min(h - 12, 255);

            // 1. Soft Dimensional Oceanic Drop Shadow
            for (int i = 10; i >= 2; i -= 2) {
                g2.setColor(new Color(2, 44, 76, 12));
                g2.fillRoundRect(cx - bw / 2 - i, cy - bh / 2 - i / 2 + 8, bw + i * 2, bh + i, 36, 36);
            }

            // 2. Crystal ice-aqua card plate with gentle aquatic gradient (no stark white)
            GradientPaint plate = new GradientPaint(
                    cx, cy - bh / 2, new Color(0xEE, 0xF9, 0xFE),
                    cx, cy + bh / 2, new Color(0xD4, 0xEF, 0xFC)
            );
            g2.setPaint(plate);
            g2.fillRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

            // Natural flowing water waves across bottom (down side)
            Shape oldPlateClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Double(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34));

            g2.setColor(new Color(0x38, 0xBD, 0xF8, 55));
            Path2D.Double pw1 = new Path2D.Double();
            pw1.moveTo(cx - bw / 2, cy + bh / 2 - 24);
            pw1.curveTo(cx - bw * 0.22, cy + bh / 2 - 38, cx + bw * 0.22, cy + bh / 2 - 12, cx + bw / 2, cy + bh / 2 - 26);
            pw1.lineTo(cx + bw / 2, cy + bh / 2);
            pw1.lineTo(cx - bw / 2, cy + bh / 2);
            pw1.closePath();
            g2.fill(pw1);

            g2.setColor(new Color(0x02, 0x84, 0xC7, 38));
            Path2D.Double pw2 = new Path2D.Double();
            pw2.moveTo(cx - bw / 2, cy + bh / 2 - 14);
            pw2.curveTo(cx - bw * 0.15, cy + bh / 2 - 25, cx + bw * 0.28, cy + bh / 2 - 6, cx + bw / 2, cy + bh / 2 - 16);
            pw2.lineTo(cx + bw / 2, cy + bh / 2);
            pw2.lineTo(cx - bw / 2, cy + bh / 2);
            pw2.closePath();
            g2.fill(pw2);

            g2.setColor(new Color(255, 255, 255, 80));
            g2.setStroke(new BasicStroke(1.2f));
            Path2D.Double pwc = new Path2D.Double();
            pwc.moveTo(cx - bw / 2, cy + bh / 2 - 14);
            pwc.curveTo(cx - bw * 0.15, cy + bh / 2 - 25, cx + bw * 0.28, cy + bh / 2 - 6, cx + bw / 2, cy + bh / 2 - 16);
            g2.draw(pwc);

            g2.setClip(oldPlateClip);

            // 3. Deep Ocean Azure Outer Rim (#0284C7) + Lagoon Cyan Inner Accent (#06B6D4)
            g2.setColor(new Color(0x02, 0x84, 0xC7));
            g2.setStroke(new BasicStroke(2.8f));
            g2.drawRoundRect(cx - bw / 2, cy - bh / 2, bw, bh, 34, 34);

            g2.setColor(new Color(0x06, 0xB6, 0xD4, 150));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(cx - bw / 2 + 3, cy - bh / 2 + 3, bw - 6, bh - 6, 30, 30);

            // 4. Subtle inner water shine
            g2.setColor(new Color(255, 255, 255, 200));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(cx - bw / 2 + 4, cy - bh / 2 + 4, bw - 8, bh - 8, 28, 28);

            // 5. Breathing ambient water border glow
            float glowAlpha = (float) ((Math.sin(glowTime) + 1.0) / 2.0 * 0.15f + 0.05f);
            g2.setColor(new Color(2, 132, 199, (int) (glowAlpha * 255)));
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawRoundRect(cx - bw / 2 + 2, cy - bh / 2 + 2, bw - 4, bh - 4, 32, 32);

            // 6. Star board inside card with smooth continuous rotation
            double cs = Math.min((bw - 40) / 16.5, (bh - 40) / 15.0);
            double hr = cs * 0.38;
            Color holeWell = new Color(0xE0, 0xF2, 0xFE);
            Color holeRim = new Color(0x7D, 0xD3, 0xFC);

            double cosA = Math.cos(angle);
            double sinA = Math.sin(angle);

            // Draw 121 cells and 3D glossy marbles
            for (int r = 0; r < BoardState.rows(); r++) {
                for (int c = 0; c < BoardState.cols(); c++) {
                    if (!BoardState.isValidPosition(r, c)) continue;

                    double lx = (c - 12) * (cs / 2.0);
                    double ly = (r - 8) * cs * 0.866;

                    double rx = lx * cosA - ly * sinA;
                    double ry = lx * sinA + ly * cosA;

                    double px = cx + rx;
                    double py = cy + ry;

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

                        // Marble 3D Sphere Radial Gradient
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

                        // Specular Highlight
                        g2.setColor(new Color(255, 255, 255, 185));
                        g2.fill(new Ellipse2D.Double(px - mr / 2, py - mr * 2 / 3, mr * 2 / 3, mr / 3));
                    }
                }
            }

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

        // Natural underwater rising bubbles: {baseXRatio, baseYRatio, radius, speedMultiplier}
        private static final double[][] WATER_BUBBLES = {
                {0.05, 0.90, 6, 0.8},
                {0.12, 0.45, 10, 1.2},
                {0.18, 0.75, 5, 0.7},
                {0.25, 0.20, 8, 1.0},
                {0.32, 0.85, 6, 0.9},
                {0.39, 0.60, 11, 1.3},
                {0.48, 0.35, 7, 0.8},
                {0.58, 0.80, 9, 1.1},
                {0.67, 0.25, 5, 0.7},
                {0.75, 0.70, 11, 1.2},
                {0.84, 0.40, 7, 0.9},
                {0.91, 0.88, 8, 1.0},
                {0.96, 0.30, 5, 0.7}
        };

        public CandyWorldBackgroundPanel() {
            this(new BorderLayout());
        }

        public CandyWorldBackgroundPanel(LayoutManager layout) {
            super(layout);
            setOpaque(true);
            setBackground(BG);
            ambientTimer = new Timer(40, e -> {
                animTime += 0.04;
                if (isShowing()) {
                    repaint();
                }
            });

            addHierarchyListener(e -> {
                if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                    if (isShowing()) {
                        if (!ambientTimer.isRunning()) ambientTimer.start();
                    } else {
                        if (ambientTimer.isRunning()) ambientTimer.stop();
                    }
                }
            });

            if (isShowing()) {
                ambientTimer.start();
            }
        }

        public void stopTimer() {
            if (ambientTimer != null) {
                ambientTimer.stop();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = getWidth();
            int h = getHeight();

            // 1. Natural Water Gradient: Sunlit surface down to crystal turquoise & serene azure lagoon
            GradientPaint waterBase = new GradientPaint(
                    0, 0, new Color(0xCE, 0xF2, 0xFE),
                    0, h, new Color(0x78, 0xCF, 0xF4)
            );
            g2.setPaint(waterBase);
            g2.fillRect(0, 0, w, h);

            // 2. Sunlight water caustics / shimmering shafts filtering through the water
            drawWaterCaustics(g2, w, h, animTime);

            // 3. Natural rolling ocean water waves at bottom
            drawNaturalWaterWaves(g2, w, h, animTime);

            // 4. Natural rising translucent underwater micro-bubbles (side marbles removed)
            drawRisingWaterBubbles(g2, w, h, animTime);

            // 5. Sparkling sunlight glints on water
            drawWaterGlints(g2, w, h, animTime);

            g2.dispose();
        }

        private void drawWaterCaustics(Graphics2D g2, int w, int h, double t) {
            // Subtle, organic shafts of sunlight shimmering down from the surface
            for (int i = 0; i < 4; i++) {
                double rx = w * (0.16 + i * 0.24) + Math.sin(t * 0.45 + i * 1.6) * (w * 0.04);
                double rw = w * 0.11;
                Path2D.Double ray = new Path2D.Double();
                ray.moveTo(rx, 0);
                ray.lineTo(rx + rw, 0);
                ray.lineTo(rx + rw * 1.6 + Math.cos(t * 0.35 + i) * 24, h * 0.72);
                ray.lineTo(rx - rw * 0.5 + Math.cos(t * 0.35 + i) * 24, h * 0.72);
                ray.closePath();

                GradientPaint rayGrad = new GradientPaint(
                        (float) rx, 0, new Color(255, 255, 255, 30),
                        (float) rx, (float) (h * 0.72), new Color(255, 255, 255, 0)
                );
                g2.setPaint(rayGrad);
                g2.fill(ray);
            }
        }

        private void drawNaturalWaterWaves(Graphics2D g2, int w, int h, double t) {
            // Layer 1: Deep Ocean Tide Wave (#0284C7, alpha ~130)
            g2.setColor(new Color(0x02, 0x84, 0xC7, 130));
            Path2D.Double p1 = new Path2D.Double();
            p1.moveTo(0, h);
            p1.lineTo(0, h - 90 + Math.sin(t * 0.55) * 8);
            p1.curveTo(w * 0.25, h - 118 + Math.cos(t * 0.5) * 6, w * 0.65, h - 72, w, h - 95);
            p1.lineTo(w, h);
            p1.closePath();
            g2.fill(p1);

            // Layer 2: Tropical Lagoon Mid-Wave (#0891B2, alpha ~150)
            g2.setColor(new Color(0x08, 0x91, 0xB2, 145));
            Path2D.Double p2 = new Path2D.Double();
            p2.moveTo(0, h);
            p2.lineTo(0, h - 60);
            p2.curveTo(w * 0.35, h - 94 + Math.cos(t * 0.65) * 7, w * 0.75, h - 44, w, h - 68);
            p2.lineTo(w, h);
            p2.closePath();
            g2.fill(p2);

            // Layer 3: Vibrant Surface Surf Wave (#38BDF8, alpha ~170)
            g2.setColor(new Color(0x38, 0xBD, 0xF8, 170));
            Path2D.Double p3 = new Path2D.Double();
            p3.moveTo(0, h);
            p3.lineTo(0, h - 35);
            p3.curveTo(w * 0.45, h - 56 + Math.sin(t * 0.7) * 5, w * 0.85, h - 28, w, h - 45);
            p3.lineTo(w, h);
            p3.closePath();
            g2.fill(p3);

            // Layer 4: Delicate White Crest / Seafoam froth ridge
            g2.setColor(new Color(255, 255, 255, 125));
            g2.setStroke(new BasicStroke(1.8f));
            Path2D.Double crest = new Path2D.Double();
            crest.moveTo(0, h - 35);
            crest.curveTo(w * 0.45, h - 56 + Math.sin(t * 0.7) * 5, w * 0.85, h - 28, w, h - 45);
            g2.draw(crest);
        }

        private void drawRisingWaterBubbles(Graphics2D g2, int w, int h, double t) {
            for (int i = 0; i < WATER_BUBBLES.length; i++) {
                double[] b = WATER_BUBBLES[i];
                double seedX = b[0];
                double seedY = b[1];
                int r = (int) b[2];
                double speed = b[3];

                // Continuous, natural upward buoyancy loop with subtle organic sway
                double period = h + 60.0;
                double curY = ((seedY * h - (t * speed * 26.0)) % period + period) % period - 30.0;
                double curX = seedX * w + Math.sin(t * 1.35 + i * 1.4) * 8.0;

                int bx = (int) curX;
                int by = (int) curY;

                // Translucent bubble body
                g2.setColor(new Color(224, 242, 254, 35));
                g2.fillOval(bx - r, by - r, r * 2, r * 2);

                // Delicate outer bubble meniscus ring
                g2.setColor(new Color(255, 255, 255, 120));
                g2.setStroke(new BasicStroke(1.1f));
                g2.drawOval(bx - r, by - r, r * 2, r * 2);

                // Upper-left glossy specular gleam
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillOval(bx - r / 2, by - r * 2 / 3, Math.max(2, r * 2 / 3), Math.max(1, r / 3));

                // Lower-right subtle water refraction rim
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fillOval(bx + r / 4, by + r / 3, Math.max(2, r / 3), Math.max(1, r / 4));
            }
        }

        private void drawWaterGlints(Graphics2D g2, int w, int h, double t) {
            double[][] sPos = {
                    {0.18, 0.28}, {0.80, 0.32}, {0.24, 0.48}, {0.76, 0.50},
                    {0.12, 0.72}, {0.88, 0.68}, {0.28, 0.86}, {0.72, 0.84}
            };
            for (int i = 0; i < sPos.length; i++) {
                int sx = (int) (w * sPos[i][0]);
                int sy = (int) (h * sPos[i][1]);
                double pulse = (Math.sin(t * 2.2 + i * 1.1) + 1.0) / 2.0;
                int alpha = (int) (pulse * 170 + 40);
                int sz = (int) (4 + pulse * 4);

                // Crisp sunlit diamond water glints
                Color starCol = (i % 2 == 0)
                        ? new Color(255, 255, 255, alpha)
                        : new Color(186, 230, 253, alpha);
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
            g2.drawString("Hop 1 ➔ Hop 2: Make one more jump over multiple times!", cx - 168, cy + 50);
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

    public static class BubbleOverlay extends JComponent {
        private static class BubbleParticle {
            double x, y, vx, vy, wobble;
            int radius;
            float life = 1.0f;
            float maxLife;
        }

        private static final List<BubbleParticle> particles = new ArrayList<>();
        private static Timer bubbleTimer;
        private static final List<java.lang.ref.WeakReference<BubbleOverlay>> activeOverlays = new ArrayList<>();

        public BubbleOverlay() {
            setOpaque(false);
            setFocusable(false);
            synchronized (activeOverlays) {
                activeOverlays.add(new java.lang.ref.WeakReference<>(this));
            }
        }

        @Override
        public boolean contains(int x, int y) {
            return false; // Mouse transparent! Clicks pass directly to UI components below
        }

        public static void spawnBubbles(Component comp, int count) {
            if (comp == null || !comp.isShowing()) return;
            Window win = SwingUtilities.getWindowAncestor(comp);
            if (win == null) return;
            if (win instanceof ChineseCheckersClient && ((ChineseCheckersClient) win).isGameActive) {
                return;
            }

            if (win instanceof RootPaneContainer) {
                RootPaneContainer rpc = (RootPaneContainer) win;
                Component gp = rpc.getGlassPane();
                if (!(gp instanceof BubbleOverlay)) {
                    BubbleOverlay bo = new BubbleOverlay();
                    rpc.setGlassPane(bo);
                    bo.setVisible(true);
                    gp = bo;
                } else if (!gp.isVisible()) {
                    gp.setVisible(true);
                }
                Point origin = SwingUtilities.convertPoint(comp, comp.getWidth() / 2, comp.getHeight() / 2, gp);
                spawnAt(origin.x, origin.y, comp.getWidth(), count);
                return;
            }

            Point origin = SwingUtilities.convertPoint(comp, comp.getWidth() / 2, comp.getHeight() / 2, win);
            spawnAt(origin.x, origin.y, comp.getWidth(), count);
        }

        public static void spawnAt(int cx, int cy, int spreadW, int count) {
            java.util.Random rnd = new java.util.Random();
            synchronized (particles) {
                int wRange = Math.max(16, spreadW / 2);
                for (int i = 0; i < count; i++) {
                    BubbleParticle p = new BubbleParticle();
                    p.x = cx + (rnd.nextDouble() - 0.5) * wRange;
                    p.y = cy + (rnd.nextDouble() - 0.5) * 10;
                    p.radius = 4 + rnd.nextInt(9);
                    p.vx = (rnd.nextDouble() - 0.5) * 3.4;
                    p.vy = - (rnd.nextDouble() * 3.6 + 2.4); // upward burst
                    p.wobble = rnd.nextDouble() * Math.PI * 2;
                    p.maxLife = 28 + rnd.nextInt(15);
                    p.life = 1.0f;
                    particles.add(p);
                }
            }

            if (bubbleTimer == null) {
                bubbleTimer = new Timer(30, e -> updateAndRepaint());
            }
            if (!bubbleTimer.isRunning()) {
                bubbleTimer.start();
            }
        }

        private static void updateAndRepaint() {
            synchronized (particles) {
                java.util.Iterator<BubbleParticle> it = particles.iterator();
                while (it.hasNext()) {
                    BubbleParticle p = it.next();
                    p.wobble += 0.12;
                    p.x += p.vx + Math.sin(p.wobble) * 0.7;
                    p.y += p.vy;
                    p.vy -= 0.09; // upward buoyancy acceleration
                    p.life -= 1.0f / p.maxLife;
                    if (p.life <= 0 || p.y < -30) {
                        it.remove();
                    }
                }
                if (particles.isEmpty() && bubbleTimer != null) {
                    bubbleTimer.stop();
                }
            }

            synchronized (activeOverlays) {
                java.util.Iterator<java.lang.ref.WeakReference<BubbleOverlay>> it = activeOverlays.iterator();
                while (it.hasNext()) {
                    BubbleOverlay o = it.next().get();
                    if (o == null) {
                        it.remove();
                    } else if (o.isShowing()) {
                        o.repaint();
                    }
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            List<BubbleParticle> copy;
            synchronized (particles) {
                if (particles.isEmpty()) return;
                copy = new ArrayList<>(particles);
            }

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            for (BubbleParticle p : copy) {
                int r = p.radius;
                int alpha = (int) (Math.max(0f, Math.min(1f, p.life)) * 255);
                int bx = (int) p.x;
                int by = (int) p.y;

                // Bubble translucent interior
                g2.setColor(new Color(220, 244, 255, (int) (alpha * 0.35)));
                g2.fillOval(bx - r, by - r, r * 2, r * 2);

                // Bubble bright outer meniscus
                g2.setColor(new Color(255, 255, 255, (int) (alpha * 0.85)));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawOval(bx - r, by - r, r * 2, r * 2);

                // Upper-left specular shine
                g2.setColor(new Color(255, 255, 255, (int) (alpha * 0.95)));
                g2.fillOval(bx - r / 2, by - r * 2 / 3, Math.max(2, r * 2 / 3), Math.max(1, r / 3));

                // Lower-right subtle reflection
                g2.setColor(new Color(255, 255, 255, (int) (alpha * 0.45)));
                g2.fillOval(bx + r / 4, by + r / 3, Math.max(2, r / 3), Math.max(1, r / 4));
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

            // Subtle outer ambient water glow
            RadialGradientPaint glow = new RadialGradientPaint(
                    new Point2D.Double(cx, cy), (float) (r * 1.35),
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{new Color(2, 132, 199, 28), new Color(6, 182, 212, 16), new Color(255, 255, 255, 0)}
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

            // Fill triangles with Ocean Azure & Lagoon Cyan gradient
            GradientPaint hexGradient = new GradientPaint(
                    cx, (float) (cy - r), CANDY_PURPLE,
                    cx, (float) (cy + r), CANDY_CYAN
            );
            g2.setPaint(hexGradient);
            g2.fillPolygon(t1);
            g2.fillPolygon(t2);

            // Crisp sunlit water outline
            g2.setColor(new Color(0x7D, 0xD3, 0xFC));
            g2.setStroke(new BasicStroke(2.4f));
            g2.drawPolygon(t1);
            g2.drawPolygon(t2);

            // Center jewel (White, Cyan, & Azure water sparkle highlight)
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
        private final int cornerRadius = 32;

        public ChineseCheckersCardPanel() {
            setOpaque(false);
        }

        public ChineseCheckersCardPanel(int width, int height) {
            this();
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
        }

        public ChineseCheckersCardPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        public ChineseCheckersCardPanel(int width, int height, LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setPreferredSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // 1. Soft layered ambient drop shadow with oceanic depth
            for (int i = 8; i >= 2; i -= 2) {
                g2.setColor(new Color(2, 44, 76, 12));
                g2.fillRoundRect(i, i / 2 + 5, w - i * 2, h - i, cornerRadius + 2, cornerRadius + 2);
            }

            // 2. Card background (clean crystal ice-aqua with very soft aquatic gradient, no stark white)
            GradientPaint bgGradient = new GradientPaint(
                    0, 0, new Color(0xEE, 0xF9, 0xFE),
                    0, h, new Color(0xD4, 0xEF, 0xFC)
            );
            g2.setPaint(bgGradient);
            g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

            // Natural flowing water waves across bottom (down side)
            Shape oldCardClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, cornerRadius, cornerRadius));

            g2.setColor(new Color(0x38, 0xBD, 0xF8, 48));
            Path2D.Double cw1 = new Path2D.Double();
            cw1.moveTo(0, h - 22);
            cw1.curveTo(w * 0.28, h - 36, w * 0.72, h - 10, w, h - 24);
            cw1.lineTo(w, h);
            cw1.lineTo(0, h);
            cw1.closePath();
            g2.fill(cw1);

            g2.setColor(new Color(0x02, 0x84, 0xC7, 32));
            Path2D.Double cw2 = new Path2D.Double();
            cw2.moveTo(0, h - 12);
            cw2.curveTo(w * 0.35, h - 24, w * 0.75, h - 5, w, h - 14);
            cw2.lineTo(w, h);
            cw2.lineTo(0, h);
            cw2.closePath();
            g2.fill(cw2);

            g2.setColor(new Color(255, 255, 255, 75));
            g2.setStroke(new BasicStroke(1.2f));
            Path2D.Double cwc = new Path2D.Double();
            cwc.moveTo(0, h - 12);
            cwc.curveTo(w * 0.35, h - 24, w * 0.75, h - 5, w, h - 14);
            g2.draw(cwc);

            g2.setClip(oldCardClip);

            // 3. Double rim: Outer Deep Ocean Azure (#0284C7) + Inner Vibrant Lagoon Aqua (#06B6D4)
            g2.setColor(new Color(0x02, 0x84, 0xC7));
            g2.setStroke(new BasicStroke(2.6f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, cornerRadius, cornerRadius);

            g2.setColor(new Color(0x06, 0xB6, 0xD4, 150));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(4, 4, w - 9, h - 9, cornerRadius - 4, cornerRadius - 4);

            // 4. Subtle inner water shine
            g2.setColor(new Color(255, 255, 255, 200));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(5, 5, w - 11, h - 11, cornerRadius - 6, cornerRadius - 6);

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
            int arc = h;

            // Soft shadow
            g2.setColor(new Color(15, 23, 42, 14));
            g2.fillRoundRect(2, 3, w - 4, h - 3, arc, arc);

            // Rounded background
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);

            // Focus glow or subtle border
            if (isFocused) {
                g2.setColor(CANDY_PURPLE);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            } else {
                g2.setColor(new Color(0x7D, 0xD3, 0xFC, 160));
                g2.setStroke(new BasicStroke(1.4f));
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
     * Enhanced Player Card Panel with Natural Water aesthetic:
     * - Chosen Boy/Lady Avatar DP with team color ring (or 3D marble for AI)
     * - Player Name & Color with live X/10 target-corner progress bar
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
        final int startCorner;
        final String avatarType;

        final JLabel nameLabel = new JLabel();
        final JLabel idLabel = new JLabel();
        final JLabel statusLabel = new JLabel();
        final JLabel timerLabel = new JLabel();
        private boolean isActive = false;
        private int goalCount = 0;

        public PlayerCardPanel(String playerName, String playerId, Color playerColor, String colorName,
                               String initials, boolean isLocalHuman, int startCorner, String avatarType) {
            this.playerName = playerName;
            this.playerId = playerId;
            this.playerColor = playerColor;
            this.colorName = colorName;
            this.initials = initials;
            this.isLocalHuman = isLocalHuman;
            this.startCorner = startCorner;
            this.avatarType = avatarType;

            setOpaque(false);
            setLayout(new BorderLayout(8, 0));
            setPreferredSize(new Dimension(202, 76));
            setMaximumSize(new Dimension(206, 76));
            setMinimumSize(new Dimension(184, 70));
            setBorder(BorderFactory.createEmptyBorder(7, 8, 9, 9));

            JPanel avatarPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int sz = 36;
                    int x = (getWidth() - sz) / 2;
                    int y = (getHeight() - sz) / 2;

                    if (avatarType != null) {
                        String effectiveAvatar = isLocalHuman ? currentAvatarType : avatarType;
                        // Draw chosen Boy/Lady DP inside team-colored ring
                        drawAvatar(g2, x + 2, y + 2, sz - 4, effectiveAvatar);
                        g2.setColor(playerColor);
                        g2.setStroke(new BasicStroke(2.6f));
                        g2.drawOval(x + 1, y + 1, sz - 2, sz - 2);

                        // Glossy team color pip at bottom-right
                        int pip = 11;
                        int px = x + sz - pip;
                        int py = y + sz - pip;
                        g2.setColor(Color.WHITE);
                        g2.fillOval(px - 1, py - 1, pip + 2, pip + 2);
                        g2.setColor(playerColor);
                        g2.fillOval(px, py, pip, pip);
                        g2.setColor(new Color(255, 255, 255, 190));
                        g2.fillOval(px + 2, py + 2, 4, 3);
                    } else {
                        // 3D marble sphere for Computer/CPU
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        int r = 15;
                        g2.setColor(new Color(0, 0, 0, 42));
                        g2.fillOval(cx - r + 1, cy - r + 2, r * 2, r * 2);
                        RadialGradientPaint sphereGrad = new RadialGradientPaint(
                                new Point2D.Double(cx - r * 0.35, cy - r * 0.38),
                                (float) (r * 1.45),
                                new float[]{0f, 0.40f, 1f},
                                new Color[]{tint(playerColor, 0.65f), playerColor, shade(playerColor, 0.40f)}
                        );
                        g2.setPaint(sphereGrad);
                        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
                        g2.setColor(new Color(255, 255, 255, 185));
                        g2.fillOval(cx - r / 2, cy - r * 2 / 3, r * 2 / 3, r / 3);
                        g2.setColor(Color.WHITE);
                        g2.setFont(new Font("SansSerif", Font.BOLD, 9));
                        FontMetrics fm = g2.getFontMetrics();
                        String lbl = initials != null ? initials : "CPU";
                        g2.drawString(lbl, cx - fm.stringWidth(lbl) / 2, cy + fm.getAscent() / 2 - 1);
                    }
                    g2.dispose();
                }
            };
            avatarPanel.setPreferredSize(new Dimension(38, 38));
            avatarPanel.setOpaque(false);
            if (avatarType != null) {
                registerAvatarComponent(avatarPanel);
            }
            add(avatarPanel, BorderLayout.WEST);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

            String displayName;
            if (isLocalHuman) {
                displayName = (playerName.equalsIgnoreCase("You") || playerName.startsWith("You")) ? "You" : (playerName + " (You)");
            } else if (playerName.equalsIgnoreCase("Computer") || playerName.equalsIgnoreCase("AI")) {
                displayName = "Computer";
            } else {
                displayName = playerName;
            }
            nameLabel.setText(displayName);
            nameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            nameLabel.setForeground(TEXT);
            nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            idLabel.setText(colorName + "  •  0/10 Goal");
            idLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
            idLabel.setForeground(MUTED);
            idLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel bottomRow = new JPanel(new BorderLayout());
            bottomRow.setOpaque(false);
            bottomRow.setAlignmentX(Component.LEFT_ALIGNMENT);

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
            info.add(Box.createVerticalStrut(3));
            info.add(bottomRow);

            add(info, BorderLayout.CENTER);
        }

        public void setGoalCount(int count) {
            this.goalCount = Math.max(0, Math.min(10, count));
            idLabel.setText(colorName + "  •  " + this.goalCount + "/10 Goal");
            idLabel.setForeground(this.goalCount == 10 ? CANDY_GREEN : MUTED);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int arc = 15;

            // 1. Soft oceanic drop shadow
            g2.setColor(new Color(0x0A, 0x25, 0x40, isActive ? 30 : 14));
            g2.fillRoundRect(2, 3, w - 4, h - 4, arc, arc);

            // 2. Natural Water card gradient
            GradientPaint gp = isActive
                    ? new GradientPaint(0, 0, new Color(0xFF, 0xFD, 0xF0), 0, h, new Color(0xDC, 0xF2, 0xFE))
                    : new GradientPaint(0, 0, new Color(0xFF, 0xFF, 0xFF), 0, h, new Color(0xE8, 0xF6, 0xFE));
            g2.setPaint(gp);
            g2.fillRoundRect(0, 0, w - 2, h - 2, arc, arc);

            // 3. Progress bar track & fill along card bottom
            int barX = 12;
            int barW = w - 26;
            int barY = h - 7;
            int barH = 3;
            g2.setColor(new Color(0xBA, 0xE6, 0xFD, 150));
            g2.fillRoundRect(barX, barY, barW, barH, barH, barH);
            if (goalCount > 0) {
                int fillW = Math.max(6, (int) Math.round(barW * (goalCount / 10.0)));
                g2.setColor(playerColor);
                g2.fillRoundRect(barX, barY, fillW, barH, barH, barH);
            }

            // 4. Border: Ocean Azure glow when active
            if (isActive) {
                g2.setStroke(new BasicStroke(2.2f));
                g2.setColor(CANDY_PURPLE);
                g2.drawRoundRect(1, 1, w - 4, h - 4, arc, arc);

                g2.setStroke(new BasicStroke(1.0f));
                g2.setColor(new Color(0x06, 0xB6, 0xD4, 70));
                g2.drawRoundRect(3, 3, w - 8, h - 8, arc - 4, arc - 4);
            } else {
                g2.setStroke(new BasicStroke(1.1f));
                g2.setColor(new Color(0x93, 0xC5, 0xFD, 150));
                g2.drawRoundRect(1, 1, w - 4, h - 4, arc, arc);
            }

            g2.dispose();
            super.paintComponent(g);
        }

        public void setActive(boolean active, int seconds, String customStatus) {
            this.isActive = active;
            if (active) {
                nameLabel.setForeground(TEXT);
                if (customStatus != null) {
                    statusLabel.setText(customStatus);
                    statusLabel.setForeground(CANDY_PINK);
                } else {
                    statusLabel.setText(isLocalHuman ? "★ YOUR TURN" : "● ACTIVE");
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
        if ("Computer".equalsIgnoreCase(name) || name.contains("Computer") || "AI".equalsIgnoreCase(name) || name.contains("AI")) return "CPU";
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
     * Maps players to their respective starting corner triangles.
     * Displays ONLY the active players participating in the match in the Players column!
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

        playerListContainer.removeAll();
        int humanIdx = 0;

        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            slotPanel.removeAll();

            if (cornerToPlayer.containsKey(slot)) {
                int pIdx = cornerToPlayer.get(slot);
                String pName = players.get(pIdx);
                Color col = BoardPanel.PALETTE[pIdx % BoardPanel.PALETTE.length];
                String cName = COLOR_NAMES[pIdx % COLOR_NAMES.length];
                boolean isBot = isComputerPlayer(pName);
                String pId = isBot ? "CPU-01" : String.format("P%03d", pIdx + 1);
                String initials = getPlayerInitials(pName);
                boolean isLocal = pName.equals(localHuman);
                String avatarForCard = isBot ? null : (isLocal ? currentAvatarType : ((humanIdx++ % 2 == 0) ? AVATAR_LADY : AVATAR_BOY));

                PlayerCardPanel card = new PlayerCardPanel(pName, pId, col, cName, initials, isLocal, slot, avatarForCard);
                boolean isActive = pName.equals(activePlayer);
                String customStatus = null;
                if (isAiMode && isBot && isAiThinking) {
                    customStatus = "Thinking...";
                }
                card.setActive(isActive, turnSecondsRemaining, customStatus);
                slotPanel.add(card);
                slotPanel.setMaximumSize(new Dimension(210, 78));
                slotPanel.setVisible(true);

                playerListContainer.add(slotPanel);
                playerListContainer.add(Box.createVerticalStrut(8));
            } else {
                slotPanel.setVisible(false);
            }

            slotPanel.revalidate();
            slotPanel.repaint();
        }

        playerListContainer.add(Box.createVerticalGlue());
        updatePlayerProgressCounts(boardPanel.getState());
        playerListContainer.revalidate();
        playerListContainer.repaint();
    }

    private void updatePlayerProgressCounts(BoardState bs) {
        if (bs == null) return;
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel != null && slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                int targetCorner = (card.startCorner + 3) % 6;
                int[][] targetCells = Board.getCornerPositions(targetCorner);
                int count = 0;
                for (int[] pos : targetCells) {
                    if (card.playerName.equals(bs.getOccupant(pos[0], pos[1]))) {
                        count++;
                    }
                }
                card.setGoalCount(count);
            }
        }
    }

    private void updatePlayerCardHighlight(String activePlayer) {
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                boolean isActive = card.playerName.equals(activePlayer);
                String customStatus = null;
                if (isAiMode && ("Computer".equals(card.playerName) || "AI".equals(card.playerName)) && isAiThinking) {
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
                if ("Computer".equals(card.playerName) || "AI".equals(card.playerName)) {
                    card.statusLabel.setText("💻 " + statusText);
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
                int arc = h;

                // Soft playful drop shadow
                g2.setColor(new Color(15, 23, 42, hover ? 40 : 25));
                g2.fillRoundRect(2, 3, w - 4, h - 3, arc, arc);

                Color fill = pressed ? baseColor.darker() : (hover ? hoverColor : baseColor);
                g2.setColor(fill);
                int btnH = pressed ? h : h - 2;
                g2.fillRoundRect(0, pressed ? 2 : 0, w, btnH, arc, arc);

                if (isBright) {
                    // Border for secondary / light button
                    g2.setColor(new Color(0x7D, 0xD3, 0xFC, 180));
                    g2.setStroke(new BasicStroke(1.4f));
                    g2.drawRoundRect(1, pressed ? 2 : 1, w - 2, btnH - 2, arc, arc);
                } else {
                    // Subtle top gloss sheen for candy pill effect
                    g2.setPaint(new GradientPaint(0, pressed ? 2 : 0, new Color(255, 255, 255, hover ? 110 : 80),
                            0, (btnH / 2), new Color(255, 255, 255, 10)));
                    g2.fillRoundRect(2, pressed ? 2 : 1, w - 4, btnH / 2, arc, arc);

                    g2.setColor(new Color(255, 255, 255, hover ? 120 : 70));
                    g2.setStroke(new BasicStroke(1.4f));
                    g2.drawRoundRect(1, pressed ? 2 : 1, w - 2, btnH - 2, arc, arc);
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
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                BubbleOverlay.spawnBubbles(btn, 12);
            }
        });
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

        JLabel subtitle = new JLabel("Multiplayer & Computer");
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

        // Splash screen timer disabled - game opens directly on MAIN_MENU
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

            homeAccountPanel.add(createIdIconButton());
        } else {
            JLabel guestLbl = new JLabel("👤 " + (currentGuestId != null ? currentGuestId : "Guest"));
            guestLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
            guestLbl.setForeground(MUTED);
            homeAccountPanel.add(guestLbl);

            homeAccountPanel.add(createIdIconButton());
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

        // 1. TOP BAR: Avatar DP (Left) + Server Status (Right)
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);

        JPanel rightStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        rightStatus.setOpaque(false);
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
        rightStatus.add(homeServerStatusBadge);
        topBar.add(rightStatus, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // 2. CENTER CONTENT: Logo -> Continuously Rotating 3D Star Board -> PLAY NOW -> Settings & How to Play
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        CandyTitleLogo logo = new CandyTitleLogo();
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(logo);

        center.add(Box.createVerticalStrut(4));

        HomeCenterStarBoard centerBoard = new HomeCenterStarBoard(390, 260);
        centerBoard.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(centerBoard);

        center.add(Box.createVerticalStrut(14));

        // PRIMARY BUTTON: PLAY NOW (directly below 3D rotating board)
        CandyPillButton playNowBtn = new CandyPillButton("▶   PLAY NOW", CANDY_PURPLE, CANDY_CYAN, 310, 52);
        playNowBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        playNowBtn.addActionListener(e -> cardLayout.show(cards, PLAY_MENU));
        center.add(playNowBtn);

        center.add(Box.createVerticalStrut(12));

        // ACTION BUTTONS ROW: SETTINGS and side-of-setting HOW TO PLAY (multiplayer & computer buttons removed from front window)
        JPanel secRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        secRow.setOpaque(false);

        JButton settingsBtn = createGameButton("⚙️   SETTINGS", CANDY_CYAN, CYAN_HOVER, 175, 42);
        settingsBtn.addActionListener(e -> showSettingsDialog());

        JButton rulesBtn = createGameButton("📖   HOW TO PLAY", CANDY_YELLOW, YELLOW_HOVER, 175, 42);
        rulesBtn.addActionListener(e -> showHowToPlayDialog());

        secRow.add(settingsBtn);
        secRow.add(rulesBtn);

        center.add(secRow);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.add(center);
        root.add(centerWrapper, BorderLayout.CENTER);

        // 3. BOTTOM BAR: Subtle Footer
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        JLabel footerBrand = new JLabel("Chinese Checkers • Deluxe Edition");
        footerBrand.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footerBrand.setForeground(MUTED);
        footerBrand.setHorizontalAlignment(SwingConstants.CENTER);
        bottomBar.add(footerBrand, BorderLayout.CENTER);

        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    private static String generateUniqueGuestId() {
        // Enforce server AuthManager.USERNAME_PATTERN: ^[A-Za-z0-9_]{3,20}$
        // "Guest_" (6 chars) + 6 hex chars = 12 chars total, strictly unique per run
        String hexSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "Guest_" + hexSuffix;
    }

    private void autoLoginGuest() {
        if (client == null || !client.isConnected()) {
            return;
        }
        if (currentGuestId == null) {
            currentGuestId = generateUniqueGuestId();
        }
        pendingGuestUsername = currentGuestId;
        pendingGuestPassword = "pass_" + pendingGuestUsername;
        setStatus("Connecting as " + pendingGuestUsername + "...");
        client.send("REGISTER", pendingGuestUsername, pendingGuestPassword);
    }

    private void navigateToMultiplayer(String initialAction) {
        connectReturnScreen = MAIN_MENU;
        if (client == null || !client.isConnected()) {
            connectSocketAsync(lastHost, lastPort, () -> {
                updateHomeServerStatus(true);
                updateSettingsStatus();
                if (sessionId == null) {
                    authReturnScreen = "CREATE".equals(initialAction) ? CREATE_ROOM : ("JOIN".equals(initialAction) ? JOIN_ROOM : LOBBY);
                    autoLoginGuest();
                } else {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    if ("CREATE".equals(initialAction)) {
                        cardLayout.show(cards, CREATE_ROOM);
                        createRoomNameField.requestFocusInWindow();
                    } else if ("JOIN".equals(initialAction)) {
                        cardLayout.show(cards, JOIN_ROOM);
                        joinRoomField.requestFocusInWindow();
                    } else {
                        cardLayout.show(cards, LOBBY);
                    }
                }
            }, error -> {
                updateHomeServerStatus(false);
                JOptionPane.showMessageDialog(this,
                        "Could not connect to game server at " + lastHost + ":" + lastPort + ".\nPlease ensure the server is running.",
                        "Server Offline",
                        JOptionPane.WARNING_MESSAGE);
            });
        } else if (sessionId == null) {
            authReturnScreen = "CREATE".equals(initialAction) ? CREATE_ROOM : ("JOIN".equals(initialAction) ? JOIN_ROOM : LOBBY);
            autoLoginGuest();
        } else {
            client.send("LIST_ROOMS");
            client.send("LOBBY");
            if ("CREATE".equals(initialAction)) {
                cardLayout.show(cards, CREATE_ROOM);
                createRoomNameField.requestFocusInWindow();
            } else if ("JOIN".equals(initialAction)) {
                cardLayout.show(cards, JOIN_ROOM);
                joinRoomField.requestFocusInWindow();
            } else {
                cardLayout.show(cards, LOBBY);
            }
        }
    }

    private void showHowToPlayDialog() {
        JDialog dialog = new JDialog(this, "How to Play & Strategy Guide", true);
        dialog.setLayout(new BorderLayout());

        JPanel rootCard = cardPanel();
        rootCard.setLayout(new BorderLayout(0, 10));
        rootCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // 1. TOP HEADER & TAB SWITCHER
        JPanel topHeader = new JPanel();
        topHeader.setLayout(new BoxLayout(topHeader, BoxLayout.Y_AXIS));
        topHeader.setOpaque(false);

        JLabel titleLbl = new JLabel("HOW TO PLAY & STRATEGY GUIDE");
        titleLbl.setFont(TITLE_FONT);
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        topHeader.add(titleLbl);

        topHeader.add(Box.createVerticalStrut(4));
        JLabel subLbl = new JLabel("Official Rules & Winning Tactics for Chinese Checkers");
        subLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subLbl.setForeground(MUTED);
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        topHeader.add(subLbl);

        topHeader.add(Box.createVerticalStrut(12));

        // TAB SWITCHER BUTTONS
        JPanel tabRow = new JPanel(new GridLayout(1, 2, 12, 0));
        tabRow.setOpaque(false);
        tabRow.setMaximumSize(new Dimension(540, 40));

        JButton btnRulesTab = new JButton("📖   HOW TO PLAY (RULES)");
        btnRulesTab.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnRulesTab.setFocusPainted(false);
        btnRulesTab.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnStrategyTab = new JButton("💡   STRATEGY & TACTICS");
        btnStrategyTab.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnStrategyTab.setFocusPainted(false);
        btnStrategyTab.setCursor(new Cursor(Cursor.HAND_CURSOR));

        tabRow.add(btnRulesTab);
        tabRow.add(btnStrategyTab);
        topHeader.add(tabRow);

        rootCard.add(topHeader, BorderLayout.NORTH);

        // 2. CENTER: CARD LAYOUT (RULES vs STRATEGY)
        CardLayout cardLayoutNav = new CardLayout();
        JPanel centerCards = new JPanel(cardLayoutNav);
        centerCards.setOpaque(false);

        // -------------------------------------------------------------
        // TAB 1: HOW TO PLAY: LEARN THE RULES
        // -------------------------------------------------------------
        JPanel rulesCol = new JPanel();
        rulesCol.setLayout(new BoxLayout(rulesCol, BoxLayout.Y_AXIS));
        rulesCol.setOpaque(false);

        // Rules Title & Intro
        rulesCol.add(createGuideSectionCard(
                "How to Play Chinese Checkers: Learn the Rules",
                "Chinese Checkers is a classic strategy board game that can be played by two to six people, though this version is a 1-on-1 duel against the computer. Despite its name, the game is of German origin (originally called Sternhalma) and is not a variation of checkers. The objective is to be the first to race all of your pieces across the hexagram-shaped board into the opposing star corner.",
                CANDY_PURPLE
        ));
        rulesCol.add(Box.createVerticalStrut(8));

        // Objective
        rulesCol.add(createGuideSectionCard(
                "🎯   Objective",
                "The goal is to move all of your marbles from your starting triangle to the triangle directly opposite it on the board.",
                CANDY_CYAN
        ));
        rulesCol.add(Box.createVerticalStrut(8));

        // Setup
        rulesCol.add(createGuideSectionCard(
                "⭐   Setup",
                "The game is played on a star-shaped board. You control the Blue marbles at the bottom, and the AI controls the Red marbles at the top. Each player starts with 10 marbles arranged in a triangular formation.",
                CANDY_ORANGE
        ));
        rulesCol.add(Box.createVerticalStrut(8));

        // Gameplay
        rulesCol.add(createGuideSectionCard(
                "🎲   Gameplay",
                "On your turn, you can move one marble. A move can be a single step to an adjacent empty hole, or a jump over an adjacent marble (yours or opponent's) into an empty hole beyond. After a jump, you can make one more jump over multiple times in a single turn to travel long distances.",
                CANDY_GREEN
        ));
        rulesCol.add(Box.createVerticalStrut(8));

        // Jump Over Multiple Times
        rulesCol.add(createGuideSectionCard(
                "⚡   Make One More Jump Over Multiple Times",
                "When jumping over an adjacent marble into an empty hole beyond, if another adjacent marble has an empty space directly behind it, you can <b>make one more jump over multiple times</b>! You can continue hopping over friendly or opponent marbles in sequence to leap across the entire board.",
                CANDY_PURPLE
        ));
        rulesCol.add(Box.createVerticalStrut(8));

        // Winning
        rulesCol.add(createGuideSectionCard(
                "🏆   Winning",
                "The first player to occupy all 10 holes in the destination triangle wins the game. Strategy involves creating jump chains while blocking your opponent's progress.",
                CANDY_PINK
        ));
        rulesCol.add(Box.createVerticalStrut(12));

        // Visual Diagram Step Carousel
        JPanel visualCard = new JPanel();
        visualCard.setLayout(new BoxLayout(visualCard, BoxLayout.Y_AXIS));
        visualCard.setBackground(new Color(250, 248, 255));
        visualCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 215, 250), 1, true),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        visualCard.setMaximumSize(new Dimension(610, 310));
        visualCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel visualTitle = new JLabel("VISUAL STEP DEMONSTRATION");
        visualTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        visualTitle.setForeground(CANDY_PURPLE);
        visualTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        visualCard.add(visualTitle);

        visualCard.add(Box.createVerticalStrut(6));

        final int[] currentPage = {0};
        String[] stepBadges = {
                "STEP 1 OF 4: ADJACENT HOP",
                "STEP 2 OF 4: SINGLE JUMP",
                "STEP 3 OF 4: MAKE ONE MORE JUMP OVER MULTIPLE TIMES",
                "STEP 4 OF 4: WINNING THE GAME"
        };
        String[] stepDescriptions = {
                "Select any of your marbles and move it <b>1 step</b> into an adjacent empty hole in any of the 6 directions.",
                "Jump over any adjacent marble (friendly or opponent) into the <b>empty space directly beyond it</b> along the same line.",
                "If another jump is open after landing, <b>make one more jump over multiple times</b>! A continuous chain of jumps lets you leap over marbles across the entire board in a single turn.",
                "Race all <b>10 of your colored marbles</b> into the opposite triangle point. The first player to completely occupy the opposite point wins the game!"
        };

        JLabel badgeLbl = new JLabel(stepBadges[0]);
        badgeLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        badgeLbl.setForeground(CANDY_ORANGE);
        badgeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        visualCard.add(badgeLbl);

        visualCard.add(Box.createVerticalStrut(6));

        JPanel diagramContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        diagramContainer.setOpaque(false);
        diagramContainer.add(new TutorialDiagramPanel(0));
        visualCard.add(diagramContainer);

        visualCard.add(Box.createVerticalStrut(6));

        JLabel descLbl = new JLabel("<html><div style='text-align: center; width: 440px; font-family: sans-serif; font-size: 11px; color: #2D2340;'>"
                + stepDescriptions[0] + "</div></html>");
        descLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        visualCard.add(descLbl);

        visualCard.add(Box.createVerticalStrut(8));

        JLabel dotsLbl = new JLabel("●   ○   ○   ○");
        dotsLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        dotsLbl.setForeground(CANDY_PURPLE);
        dotsLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        visualCard.add(dotsLbl);

        visualCard.add(Box.createVerticalStrut(8));

        JPanel navRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        navRow.setOpaque(false);

        JButton prevBtn = createGameButton("← PREVIOUS", SECONDARY_BTN, SECONDARY_BTN_HOVER, 120, 34);
        prevBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        prevBtn.setEnabled(false);

        JButton nextBtn = createGameButton("NEXT →", CANDY_GREEN, GREEN_HOVER, 120, 34);
        nextBtn.setFont(new Font("SansSerif", Font.BOLD, 11));

        Runnable updatePage = () -> {
            badgeLbl.setText(stepBadges[currentPage[0]]);
            descLbl.setText("<html><div style='text-align: center; width: 440px; font-family: sans-serif; font-size: 11px; color: #2D2340;'>"
                    + stepDescriptions[currentPage[0]] + "</div></html>");
            diagramContainer.removeAll();
            diagramContainer.add(new TutorialDiagramPanel(currentPage[0]));
            diagramContainer.revalidate();
            diagramContainer.repaint();

            String[] dots = {"●   ○   ○   ○", "○   ●   ○   ○", "○   ○   ●   ○", "○   ○   ○   ●"};
            dotsLbl.setText(dots[currentPage[0]]);

            prevBtn.setEnabled(currentPage[0] > 0);
            nextBtn.setText(currentPage[0] == 3 ? "RESET ↺" : "NEXT →");
            visualCard.revalidate();
            visualCard.repaint();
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
            } else {
                currentPage[0] = 0;
            }
            updatePage.run();
        });

        navRow.add(prevBtn);
        navRow.add(nextBtn);
        visualCard.add(navRow);

        rulesCol.add(visualCard);

        JScrollPane rulesScroll = new JScrollPane(rulesCol);
        rulesScroll.setBorder(null);
        rulesScroll.setOpaque(false);
        rulesScroll.getViewport().setOpaque(false);
        rulesScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rulesScroll.getVerticalScrollBar().setUnitIncrement(16);

        centerCards.add(rulesScroll, "RULES");

        // -------------------------------------------------------------
        // TAB 2: CHINESE CHECKERS STRATEGY: TIPS, TACTICS & OPENINGS
        // -------------------------------------------------------------
        JPanel strategyCol = new JPanel();
        strategyCol.setLayout(new BoxLayout(strategyCol, BoxLayout.Y_AXIS));
        strategyCol.setOpaque(false);

        strategyCol.add(createGuideSectionCard(
                "Chinese Checkers Strategy: Tips, Tactics & Openings",
                "Chinese Checkers is a classic strategy board game that can be played by two to six people, though this version is a 1-on-1 duel against the computer. Despite its name, the game is of German origin (originally called Sternhalma) and is not a variation of checkers. The objective is to be the first to race all of your pieces across the hexagram-shaped board into the opposing star corner.",
                CANDY_ORANGE
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        // 1. Chain Jumps
        strategyCol.add(createGuideSectionCard(
                "⚡   Chain Jumps (Make One More Jump Over Multiple Times)",
                "Look for opportunities to create 'ladders' or chains of pieces that allow you to make one more jump over multiple times in one turn. A well-planned multi-jump chain can move a marble across the entire board.",
                CANDY_YELLOW
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        // 2. Keep Pieces Together
        strategyCol.add(createGuideSectionCard(
                "🤝   Keep Pieces Together",
                "Isolated pieces are slower to move. Keeping your pieces somewhat connected allows them to jump over each other and maintain momentum.",
                CANDY_PURPLE
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        // 3. Block the Opponent
        strategyCol.add(createGuideSectionCard(
                "🛡️   Block the Opponent",
                "Since you are moving towards each other, try to leave pieces in positions that block your opponent's best jumping paths while still advancing your own marbles.",
                CANDY_RED
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        // 4. Use the Center
        strategyCol.add(createGuideSectionCard(
                "🎯   Use the Center",
                "Moving through the center of the board often provides more jumping opportunities than hugging the edges. The center is a highway for efficient marble movement.",
                CANDY_GREEN
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        // 5. Don't Leave Stragglers
        strategyCol.add(createGuideSectionCard(
                "🏃   Don't Leave Stragglers",
                "Avoid leaving pieces behind in your starting triangle. A single straggler can cost you the game as it has no pieces to jump over and must move one step at a time.",
                CANDY_CYAN
        ));
        strategyCol.add(Box.createVerticalStrut(8));

        JScrollPane strategyScroll = new JScrollPane(strategyCol);
        strategyScroll.setBorder(null);
        strategyScroll.setOpaque(false);
        strategyScroll.getViewport().setOpaque(false);
        strategyScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        strategyScroll.getVerticalScrollBar().setUnitIncrement(16);

        centerCards.add(strategyScroll, "STRATEGY");

        rootCard.add(centerCards, BorderLayout.CENTER);

        // TAB SWITCHING ACTIONS & STYLING
        Runnable updateTabs = () -> {
            // Updated dynamically on click
        };

        btnRulesTab.addActionListener(e -> {
            cardLayoutNav.show(centerCards, "RULES");
            btnRulesTab.setBackground(CANDY_PURPLE);
            btnRulesTab.setForeground(Color.WHITE);
            btnRulesTab.setBorder(BorderFactory.createLineBorder(PURPLE_HOVER, 2, true));
            btnStrategyTab.setBackground(Color.WHITE);
            btnStrategyTab.setForeground(TEXT);
            btnStrategyTab.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1, true));
        });

        btnStrategyTab.addActionListener(e -> {
            cardLayoutNav.show(centerCards, "STRATEGY");
            btnStrategyTab.setBackground(CANDY_ORANGE);
            btnStrategyTab.setForeground(Color.WHITE);
            btnStrategyTab.setBorder(BorderFactory.createLineBorder(ORANGE_HOVER, 2, true));
            btnRulesTab.setBackground(Color.WHITE);
            btnRulesTab.setForeground(TEXT);
            btnRulesTab.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1, true));
        });

        // Initial tab styling (Rules active)
        btnRulesTab.setBackground(CANDY_PURPLE);
        btnRulesTab.setForeground(Color.WHITE);
        btnRulesTab.setBorder(BorderFactory.createLineBorder(PURPLE_HOVER, 2, true));
        btnStrategyTab.setBackground(Color.WHITE);
        btnStrategyTab.setForeground(TEXT);
        btnStrategyTab.setBorder(BorderFactory.createLineBorder(PANEL_BORDER, 1, true));

        // 3. BOTTOM BAR: CLOSE BUTTON
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
        bottomBar.setOpaque(false);

        JButton closeBtn = createGameButton("✓   GOT IT!", CANDY_GREEN, GREEN_HOVER, 160, 40);
        closeBtn.addActionListener(e -> dialog.dispose());
        bottomBar.add(closeBtn);

        rootCard.add(bottomBar, BorderLayout.SOUTH);

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(rootCard, BorderLayout.CENTER);

        dialog.setContentPane(root);
        dialog.setSize(720, 680);
        dialog.setPreferredSize(new Dimension(720, 680));
        dialog.setResizable(true);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createGuideSectionCard(String title, String body, Color accentColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accentColor != null ? accentColor : PANEL_BORDER, 1, true),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        card.setMaximumSize(new Dimension(590, 220));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI Emoji", Font.BOLD, 13));
        titleLbl.setForeground(accentColor != null ? accentColor : CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(4));

        JLabel bodyLbl = new JLabel("<html><div style='width: 520px; font-family: sans-serif; font-size: 11px; color: #2D2340; line-height: 1.35;'>"
                + body + "</div></html>");
        bodyLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(bodyLbl);

        return card;
    }

    // ------------------------------------------------------------------
    // 3. PLAY MENU SCREEN
    // ------------------------------------------------------------------

    private JPanel buildPlayMenuPanel() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(480, 390));
        card.setMaximumSize(new Dimension(500, 410));
        card.setBorder(BorderFactory.createEmptyBorder(28, 36, 28, 36));

        JLabel title = new JLabel("SELECT GAME MODE");
        title.setFont(TITLE_FONT);
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(6));

        JLabel sub = new JLabel("Challenge the computer or play with friends online");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(28));

        // 🤖 PLAY WITH COMPUTER
        JButton aiButton = createGameButton("🤖   PLAY WITH COMPUTER", PRIMARY_BTN, PRIMARY_BTN_HOVER, 320, 50);
        aiButton.addActionListener(e -> cardLayout.show(cards, AI_DIFFICULTY));
        card.add(aiButton);

        card.add(Box.createVerticalStrut(14));

        // 👥 PLAY WITH FRIENDS
        JButton friendsButton = createGameButton("👥   PLAY WITH FRIENDS", CANDY_CYAN, CYAN_HOVER, 320, 50);
        friendsButton.addActionListener(e -> navigateToMultiplayer(null));
        card.add(friendsButton);

        card.add(Box.createVerticalStrut(20));

        // ← BACK
        JButton backButton = createGameButton("←   BACK TO MAIN MENU", SECONDARY_BTN, SECONDARY_BTN_HOVER, 320, 44);
        backButton.addActionListener(e -> cardLayout.show(cards, MAIN_MENU));
        card.add(backButton);

        root.add(card);
        return wrapWithGear(root);
    }

    // ------------------------------------------------------------------
    // 4. PLAY WITH COMPUTER (DIFFICULTY & PLAYER COUNT SELECTION SCREEN)
    // ------------------------------------------------------------------

    private JPanel buildAiDifficultyPanel() {
        JPanel rootWrapper = new JPanel(new GridBagLayout());
        rootWrapper.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(860, 480));
        card.setMaximumSize(new Dimension(880, 500));
        card.setBorder(BorderFactory.createEmptyBorder(22, 28, 20, 28));

        // Top Header
        JPanel topHeader = new JPanel();
        topHeader.setOpaque(false);
        topHeader.setLayout(new BoxLayout(topHeader, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("PLAY WITH COMPUTER");
        title.setFont(TITLE_FONT);
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        topHeader.add(title);

        topHeader.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("Choose number of players and difficulty level");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        topHeader.add(sub);

        card.add(topHeader);
        card.add(Box.createVerticalStrut(14));

        // Center Area: Left Column (Players) | Center Column (Play & Back) | Right Column (Difficulty)
        JPanel columnsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 28, 10));
        columnsPanel.setOpaque(false);

        // --- LEFT COLUMN: NUMBER OF PLAYERS ---
        JPanel leftCol = new JPanel();
        leftCol.setOpaque(false);
        leftCol.setLayout(new BoxLayout(leftCol, BoxLayout.Y_AXIS));

        JLabel leftHeader = new JLabel("👥  NUMBER OF PLAYERS", SwingConstants.CENTER);
        leftHeader.setFont(SECTION_FONT);
        leftHeader.setForeground(CANDY_PURPLE);
        leftHeader.setAlignmentX(Component.CENTER_ALIGNMENT);
        leftCol.add(leftHeader);
        leftCol.add(Box.createVerticalStrut(12));

        SelectableGameButton[] playerBtns = new SelectableGameButton[5];
        String[] playerLabels = {
                "1 Computer   (2 Players)",
                "2 Computers (3 Players)",
                "3 Computers (4 Players)",
                "4 Computers (5 Players)",
                "5 Computers (6 Players)"
        };
        int[] playerCounts = {2, 3, 4, 5, 6};

        for (int i = 0; i < 5; i++) {
            final int count = playerCounts[i];
            final int idx = i;
            playerBtns[i] = new SelectableGameButton(
                    playerLabels[i],
                    count == selectedPlayerCount,
                    CANDY_CYAN,
                    CYAN_HOVER,
                    240,
                    40
            );
            playerBtns[i].setAlignmentX(Component.CENTER_ALIGNMENT);
            playerBtns[i].addActionListener(e -> {
                selectedPlayerCount = count;
                for (int j = 0; j < 5; j++) {
                    playerBtns[j].setSelectedState(j == idx);
                }
                updateConfigSummaryText();
            });
            leftCol.add(playerBtns[i]);
            if (i < 4) leftCol.add(Box.createVerticalStrut(6));
        }

        // --- RIGHT COLUMN: DIFFICULTY LEVEL ---
        JPanel rightCol = new JPanel();
        rightCol.setOpaque(false);
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));

        JLabel rightHeader = new JLabel("⚡  DIFFICULTY LEVEL", SwingConstants.CENTER);
        rightHeader.setFont(SECTION_FONT);
        rightHeader.setForeground(CANDY_PURPLE);
        rightHeader.setAlignmentX(Component.CENTER_ALIGNMENT);
        rightCol.add(rightHeader);
        rightCol.add(Box.createVerticalStrut(12));

        SelectableGameButton[] diffBtns = new SelectableGameButton[3];
        String[] diffLabels = {"🟢   EASY", "🟡   MEDIUM", "🔴   HARD"};
        String[] diffKeys = {"EASY", "MEDIUM", "HARD"};
        Color[] diffColors = {EASY_COLOR, MEDIUM_COLOR, HARD_COLOR};
        Color[] diffHovers = {EASY_HOVER, MEDIUM_HOVER, HARD_HOVER};

        for (int i = 0; i < 3; i++) {
            final String dKey = diffKeys[i];
            final int idx = i;
            diffBtns[i] = new SelectableGameButton(
                    diffLabels[i],
                    dKey.equals(selectedDifficulty),
                    diffColors[i],
                    diffHovers[i],
                    230,
                    42
            );
            diffBtns[i].setAlignmentX(Component.CENTER_ALIGNMENT);
            diffBtns[i].addActionListener(e -> {
                selectedDifficulty = dKey;
                for (int j = 0; j < 3; j++) {
                    diffBtns[j].setSelectedState(j == idx);
                }
                updateConfigSummaryText();
            });
            rightCol.add(diffBtns[i]);
            if (i < 2) rightCol.add(Box.createVerticalStrut(10));
        }

        // --- CENTER COLUMN: PLAY & BACK (BETWEEN THIS TWO) ---
        JPanel centerCol = new JPanel();
        centerCol.setOpaque(false);
        centerCol.setLayout(new BoxLayout(centerCol, BoxLayout.Y_AXIS));
        centerCol.setPreferredSize(new Dimension(210, 260));

        centerCol.add(Box.createVerticalStrut(28));

        JButton playBtn = createGameButton("▶   START GAME", CANDY_PURPLE, PURPLE_HOVER, 200, 50);
        playBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
        playBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        playBtn.addActionListener(e -> startAiGame(selectedPlayerCount, selectedDifficulty));
        centerCol.add(playBtn);

        centerCol.add(Box.createVerticalStrut(12));

        JButton backBtn = createGameButton("←   BACK", SECONDARY_BTN, SECONDARY_BTN_HOVER, 200, 42);
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> cardLayout.show(cards, PLAY_MENU));
        centerCol.add(backBtn);

        centerCol.add(Box.createVerticalStrut(10));

        JLabel timerHdr = new JLabel("⏱ TURN TIMER", SwingConstants.CENTER);
        timerHdr.setFont(new Font("SansSerif", Font.BOLD, 11));
        timerHdr.setForeground(CANDY_PURPLE);
        timerHdr.setAlignmentX(Component.CENTER_ALIGNMENT);
        centerCol.add(timerHdr);
        centerCol.add(Box.createVerticalStrut(4));

        JPanel timerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        timerRow.setOpaque(false);
        timerRow.setMaximumSize(new Dimension(210, 36));
        int[] timerChoices = {15, 30, 60};
        SelectableGameButton[] tBtns = new SelectableGameButton[3];
        for (int i = 0; i < timerChoices.length; i++) {
            final int sec = timerChoices[i];
            final int tIdx = i;
            tBtns[i] = new SelectableGameButton(sec + "s", sec == selectedTurnSeconds, CANDY_CYAN, CYAN_HOVER, 56, 30);
            tBtns[i].setFont(new Font("SansSerif", Font.BOLD, 11));
            tBtns[i].addActionListener(e -> {
                selectedTurnSeconds = sec;
                for (int j = 0; j < tBtns.length; j++) {
                    tBtns[j].setSelectedState(j == tIdx);
                }
                updateConfigSummaryText();
            });
            timerRow.add(tBtns[i]);
        }
        centerCol.add(timerRow);

        centerCol.add(Box.createVerticalStrut(10));

        configSummaryLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        configSummaryLabel.setForeground(TEXT);
        configSummaryLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        updateConfigSummaryText();
        centerCol.add(configSummaryLabel);

        // Place columns in order: Left (Players), Center (Play & Back), Right (Difficulty)
        columnsPanel.add(leftCol);
        columnsPanel.add(centerCol);
        columnsPanel.add(rightCol);

        card.add(columnsPanel);
        rootWrapper.add(card);

        return wrapWithGear(rootWrapper);
    }

    private void updateConfigSummaryText() {
        int bots = selectedPlayerCount - 1;
        String pText = bots == 1 ? "1 Computer (2P)" : (bots + " Computers (" + selectedPlayerCount + "P)");
        configSummaryLabel.setText("<html><center style='color:#475569;'><b>SELECTED:</b><br><span style='color:#8E44E8;'>" + pText + "</span> • <span style='color:#FF8A00;'>" + selectedDifficulty + "</span> • <span style='color:#0284C7;'>" + selectedTurnSeconds + "s</span></center></html>");
    }

    private void selectDifficulty(String diff) {
        this.selectedDifficulty = diff;
        updateConfigSummaryText();
    }

    private void onStartAiGameClicked() {
        startAiGame(selectedPlayerCount, selectedDifficulty);
    }

    // ------------------------------------------------------------------
    // AI GAME ENGINE & 30-SECOND TURN TIMER INTEGRATION
    // ------------------------------------------------------------------

    private void startAiGame(String difficulty) {
        startAiGame(selectedPlayerCount, difficulty);
    }

    private void startAiGame(int totalPlayers, String difficulty) {
        cleanupActiveGame();

        isAiMode = true;
        aiDifficulty = difficulty;
        this.selectedPlayerCount = totalPlayers;
        String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        List<String> gamePlayers = new ArrayList<>();
        if (totalPlayers == 2) {
            // Setup rule: "You control the Blue marbles at the bottom, and the AI controls the Red marbles at the top."
            // Computer (Player 1, Red at Top = CORNER_TOP)
            // You (Player 2, Blue at Bottom = CORNER_BOTTOM)
            gamePlayers.add("Computer");
            gamePlayers.add(player);
        } else {
            gamePlayers.add(player);
            int botCount = totalPlayers - 1;
            for (int i = 1; i <= botCount; i++) {
                gamePlayers.add(botCount == 1 ? "Computer" : ("Computer " + i));
            }
        }

        aiGame = new ChineseCheckersGame(gamePlayers);
        aiGame.startGame();

        isGameActive = true;
        gameStartTimeMillis = System.currentTimeMillis();

        String firstPlayer = aiGame.getCurrentPlayer();
        boolean isHumanTurn = firstPlayer.equals(player);

        boardPanel.clearLastMove();
        boardPanel.setInteractive(isHumanTurn);
        boardPanel.setPlayers(gamePlayers);
        boardPanel.setMyUsername(player);
        boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), firstPlayer);

        String botLabel = (totalPlayers - 1) == 1 ? "1 COMPUTER" : ((totalPlayers - 1) + " COMPUTERS");
        hudBadgeLabel.setText(botLabel + "  •  " + getDifficultyBadgeText(difficulty));

        totalMovesInGame = 0;
        updateEastTimerDisplay();

        updateSixPlayerSlots(gamePlayers, firstPlayer);
        updateTurnHud(firstPlayer);

        startTotalGameTimer();
        resetAndStartTurnTimer(firstPlayer);

        cardLayout.show(cards, GAME);
        if (isHumanTurn) {
            setStatus("Game started. Your turn (Blue marbles at bottom)!");
        } else {
            setStatus("Game started. Computer's turn (Red marbles at top)...");
            scheduleAiMove();
        }
    }

    private String getDifficultyBadgeText(String difficulty) {
        switch (difficulty) {
            case "EASY":
                return "● EASY";
            case "HARD":
                return "● HARD";
            default:
                return "● MEDIUM";
        }
    }

    private void startTotalGameTimer() {
        if (totalGameTimer != null) {
            totalGameTimer.stop();
        }
        totalGameTimer = new Timer(1000, e -> {
            if (isGameActive && !isGamePaused && gameStartTimeMillis > 0) {
                long elapsedSec = (System.currentTimeMillis() - gameStartTimeMillis) / 1000;
                gameTimeLabel.setText(String.format("MATCH TIME %02d:%02d", elapsedSec / 60, elapsedSec % 60));
                eastMatchTimeLabel.setText(String.format("⏱ %02d:%02d", elapsedSec / 60, elapsedSec % 60));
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
        int configured = isAiMode ? selectedTurnSeconds : activeTurnTimeLimitSeconds;
        turnSecondsRemaining = (configured >= 10 && configured <= 120) ? configured : TURN_TIME_LIMIT_SECONDS;
        updateTimerDisplay();
        if (!isGamePaused) {
            resumeTurnTimerWithoutReset();
        }
    }

    private void resumeTurnTimerWithoutReset() {
        stopTurnTimer();
        if (!isGameActive || isGamePaused) {
            return;
        }
        updateTimerDisplay();
        turnCountdownTimer = new Timer(1000, e -> {
            if (!isGameActive || isGamePaused) {
                stopTurnTimer();
                return;
            }

            turnSecondsRemaining--;
            String localName = (myUsername != null && !myUsername.isBlank()) ? myUsername : currentGuestId;
            if (turnSecondsRemaining > 0 && turnSecondsRemaining <= 5
                    && (currentActivePlayerName.equals("You") || currentActivePlayerName.equals(localName))) {
                SoundEngine.playTickWarning();
            }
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
        if (isGamePaused) {
            return;
        }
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
     * If a player does not move any ball within 30s, the game automatically executes a valid move for them!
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
                    card.statusLabel.setText("⏰ AUTO-PLAY");
                    card.statusLabel.setForeground(DANGER);
                    card.timerLabel.setText("00s");
                    card.timerLabel.setForeground(DANGER);
                }
            }
        }

        boardPanel.setInteractive(false);
        setStatus("⏰ TIME'S UP! AUTO-PLAYING MOVE FOR " + timedOutPlayer.toUpperCase());

        // 2. Short pause then automatically perform a legal move
        Timer passTimer = new Timer(180, e -> {
            ((Timer) e.getSource()).stop();

            if (!isGameActive) return;

            if (isAiMode && aiGame != null) {
                cancelAiTask();
                AiMove autoMove = findBestAiMove(timedOutPlayer, "MEDIUM");
                if (autoMove != null) {
                    boolean moved = aiGame.makeMove(timedOutPlayer, autoMove.fromRow, autoMove.fromCol, autoMove.toRow, autoMove.toCol);
                    if (moved) {
                        totalMovesInGame++;
                        updateEastTimerDisplay();
                        boardPanel.setLastMove(autoMove.fromRow, autoMove.fromCol, autoMove.toRow, autoMove.toCol);
                        setStatus("⏰ TIME'S UP! AUTO-PLAYED (" + autoMove.fromRow + "," + autoMove.fromCol + ") → (" + autoMove.toRow + "," + autoMove.toCol + ") FOR " + timedOutPlayer);

                        boardPanel.startPieceAnimation(autoMove.fromRow, autoMove.fromCol, autoMove.toRow, autoMove.toCol, timedOutPlayer, () -> {
                            boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), aiGame.getCurrentPlayer());

                            String localHuman = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
                            if (aiGame.isFinished() || aiGame.getBoard().hasPlayerWon(timedOutPlayer)) {
                                isGameActive = false;
                                boardPanel.setInteractive(false);
                                cancelAiTask();
                                stopTurnTimer();
                                if (totalGameTimer != null) totalGameTimer.stop();
                                long duration = System.currentTimeMillis() - gameStartTimeMillis;
                                boolean humanWon = timedOutPlayer.equals(localHuman);
                                recordAiMatchOutcome(humanWon);
                                showGameOverDialog(humanWon, "GAME OVER\n\n" + timedOutPlayer + " won the match!", duration);
                                return;
                            }

                            String nextP = aiGame.getCurrentPlayer();
                            handleNextTurnAfterAi(nextP);
                        });
                        return;
                    }
                }

                // Fallback if completely stuck
                String nextPlayer = aiGame.skipTurn();
                boardPanel.clearLastMove();
                boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), nextPlayer);
                handleNextTurnAfterAi(nextPlayer);
            } else {
                // In multiplayer, the server is authoritative and will automatically execute auto-move and broadcast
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

    private boolean isComputerPlayer(String name) {
        if (name == null || name.isBlank()) return false;
        return name.startsWith("Computer") || "AI".equalsIgnoreCase(name) || name.contains("CPU");
    }

    private void handleAiGamePlayerMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isGameActive) return;

        String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        boolean moved = aiGame.makeMove(player, fromRow, fromCol, toRow, toCol);
        if (!moved) {
            SoundEngine.playInvalid();
            setStatus("Invalid move. Select a piece to see valid destinations.");
            return;
        }

        if (Math.abs(toRow - fromRow) > 1 || Math.abs(toCol - fromCol) > 2) {
            SoundEngine.playJump();
        } else {
            SoundEngine.playMove();
        }

        totalMovesInGame++;
        updateEastTimerDisplay();

        boardPanel.setLastMove(fromRow, fromCol, toRow, toCol);

        // Smooth piece animation
        boardPanel.startPieceAnimation(fromRow, fromCol, toRow, toCol, player, () -> {
            boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), aiGame.getCurrentPlayer());
            updatePlayerProgressCounts(boardPanel.getState());

            if (aiGame.isFinished() || aiGame.getBoard().hasPlayerWon(player)) {
                isGameActive = false;
                boardPanel.setInteractive(false);
                stopTurnTimer();
                if (totalGameTimer != null) totalGameTimer.stop();
                long duration = System.currentTimeMillis() - gameStartTimeMillis;
                recordAiMatchOutcome(true);
                showGameOverDialog(true, "🏆 YOU WON!\n\nAll 10 pieces reached the target.", duration);
                return;
            }

            // Move completed: advance to next player (Computer or Human)
            String curr = aiGame.getCurrentPlayer();
            if (isComputerPlayer(curr)) {
                updateTurnHud(curr);
                resetAndStartTurnTimer(curr);
                scheduleAiMove();
            } else {
                updateTurnHud(curr);
                resetAndStartTurnTimer(curr);
                boardPanel.setInteractive(true);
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

        int delay = "EASY".equals(aiDifficulty) ? 120 : ("HARD".equals(aiDifficulty) ? 220 : 160);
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
        if (!isGameActive || !isAiMode || aiGame == null) {
            cancelAiTask();
            return;
        }

        String botName = aiGame.getCurrentPlayer();
        if (!isComputerPlayer(botName)) {
            cancelAiTask();
            return;
        }

        AiMove bestMove = findBestAiMove(botName, aiDifficulty);

        if (bestMove == null) {
            cancelAiTask();
            String nextP = aiGame.skipTurn();
            handleNextTurnAfterAi(nextP);
            return;
        }

        boolean moved = aiGame.makeMove(botName, bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol);
        if (!moved) {
            cancelAiTask();
            String nextP = aiGame.skipTurn();
            handleNextTurnAfterAi(nextP);
            return;
        }

        if (Math.abs(bestMove.toRow - bestMove.fromRow) > 1 || Math.abs(bestMove.toCol - bestMove.fromCol) > 2) {
            SoundEngine.playJump();
        } else {
            SoundEngine.playMove();
        }

        totalMovesInGame++;
        updateEastTimerDisplay();

        boardPanel.setLastMove(bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol);

        // Smooth piece animation for Computer move
        boardPanel.startPieceAnimation(bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol, botName, () -> {
            boardPanel.updateState(BoardState.parse(aiGame.getBoard().getBoardState().toString()), aiGame.getCurrentPlayer());
            updatePlayerProgressCounts(boardPanel.getState());

            if (aiGame.isFinished() || aiGame.getBoard().hasPlayerWon(botName)) {
                isGameActive = false;
                boardPanel.setInteractive(false);
                cancelAiTask();
                stopTurnTimer();
                if (totalGameTimer != null) totalGameTimer.stop();
                long duration = System.currentTimeMillis() - gameStartTimeMillis;
                recordAiMatchOutcome(false);
                showGameOverDialog(false, "GAME OVER\n\n" + botName + " won the match!", duration);
                return;
            }

            // Computer single move completed: advance to next player (another bot or human)
            cancelAiTask();
            String nextP = aiGame.getCurrentPlayer();
            handleNextTurnAfterAi(nextP);
        });
    }

    private void handleNextTurnAfterAi(String nextP) {
        String human = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
        if (isComputerPlayer(nextP)) {
            updateTurnHud(nextP);
            resetAndStartTurnTimer(nextP);
            scheduleAiMove();
        } else {
            updateTurnHud(human);
            resetAndStartTurnTimer(human);
            boardPanel.setInteractive(true);
        }
    }

    private static final int[][] DIRECTIONS = {
            {-1, -1}, {-1, 1},
            {0, -2},  {0, 2},
            {1, -1},  {1, 1}
    };

    private static boolean isPositionInArray(int r, int c, int[][] positions) {
        if (positions == null) return false;
        for (int[] p : positions) {
            if (p[0] == r && p[1] == c) return true;
        }
        return false;
    }

    private AiMove findBestAiMove(String botName, String difficulty) {
        List<AiMove> moves = new ArrayList<>();
        Board board = aiGame.getBoard();
        MoveValidator validator = aiGame.getMoveValidator();

        for (int r = 0; r < Board.getRows(); r++) {
            for (int c = 0; c < Board.getCols(); c++) {
                if (!botName.equals(board.getPiece(r, c))) continue;

                // Normal hops
                for (int[] hop : validator.getValidHopDestinations(r, c)) {
                    double score = evaluateAiMove(botName, r, c, hop[0], hop[1], false, difficulty);
                    moves.add(new AiMove(r, c, hop[0], hop[1], false, score));
                }

                // Single jumps (detect all valid jump destinations across all directions)
                for (int[] jump : validator.getValidJumpDestinations(r, c)) {
                    double score = evaluateAiMove(botName, r, c, jump[0], jump[1], true, difficulty);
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

    private double evaluateAiMove(String botName, int fromR, int fromC, int toR, int toC, boolean isJump, String difficulty) {
        List<String> players = aiGame.getPlayers();
        int pIndex = players.indexOf(botName);
        int[] corners = Board.getCornersForPlayerCount(players.size());
        int startCorner = (corners != null && pIndex >= 0 && pIndex < corners.length) ? corners[pIndex] : 0;
        int targetCorner = (startCorner + 3) % 6;

        int[][] targetPositions = Board.getCornerPositions(targetCorner);
        int[][] startPositions = Board.getCornerPositions(startCorner);

        double goalR = 0, goalC = 0;
        for (int[] p : targetPositions) {
            goalR += p[0];
            goalC += p[1];
        }
        goalR /= targetPositions.length;
        goalC /= targetPositions.length;

        double distOld = Math.hypot(fromR - goalR, (fromC - goalC) * 0.866);
        double distNew = Math.hypot(toR - goalR, (toC - goalC) * 0.866);
        double forwardProgress = distOld - distNew;

        boolean entersTarget = isPositionInArray(toR, toC, targetPositions) && !isPositionInArray(fromR, fromC, targetPositions);
        boolean leavesTarget = isPositionInArray(fromR, fromC, targetPositions) && !isPositionInArray(toR, toC, targetPositions);
        boolean leavesHome = isPositionInArray(fromR, fromC, startPositions) && !isPositionInArray(toR, toC, startPositions);

        if (leavesTarget) {
            return -500.0; // Never leave target corner once in
        }

        Board board = aiGame.getBoard();
        MoveValidator validator = aiGame.getMoveValidator();

        // -------------------------------------------------------------
        // STRATEGY 1: Chain Jumps (Ladders & multi-jump opportunities)
        // -------------------------------------------------------------
        double chainBonus = 0;
        if (isJump) {
            chainBonus += ("HARD".equals(difficulty) ? 16.0 : ("MEDIUM".equals(difficulty) ? 10.0 : 4.0));
            // Simulate move to check if landing opens up next jump in a ladder
            board.movePiece(fromR, fromC, toR, toC);
            List<int[]> followUps = validator.getValidJumpDestinations(toR, toC);
            board.movePiece(toR, toC, fromR, fromC);
            if (followUps != null && !followUps.isEmpty()) {
                chainBonus += ("HARD".equals(difficulty) ? 18.0 : ("MEDIUM".equals(difficulty) ? 10.0 : 4.0));
            }
        }

        // -------------------------------------------------------------
        // STRATEGY 2: Keep Pieces Together (Connected pack cohesion)
        // -------------------------------------------------------------
        double cohesionBonus = 0;
        int nearbyTeammates = 0;
        for (int r = 0; r < Board.getRows(); r++) {
            for (int c = 0; c < Board.getCols(); c++) {
                if ((r != fromR || c != fromC) && botName.equals(board.getPiece(r, c))) {
                    double d = Math.hypot(toR - r, (toC - c) * 0.866);
                    if (d <= 3.8) {
                        nearbyTeammates++;
                    }
                }
            }
        }
        if (nearbyTeammates >= 1 && nearbyTeammates <= 4) {
            cohesionBonus = ("HARD".equals(difficulty) ? 12.0 : ("MEDIUM".equals(difficulty) ? 6.0 : 2.0));
        } else if (nearbyTeammates == 0) {
            cohesionBonus = ("HARD".equals(difficulty) ? -14.0 : ("MEDIUM".equals(difficulty) ? -7.0 : 0.0));
        }

        // -------------------------------------------------------------
        // STRATEGY 3: Block the Opponent (Choke point obstruction)
        // -------------------------------------------------------------
        double blockBonus = 0;
        String opponent = players.get(0).equals(botName) ? (players.size() > 1 ? players.get(1) : null) : players.get(0);
        if (opponent != null) {
            boolean inCenterCorridor = Math.abs(toC - 12) <= 2 && toR >= 5 && toR <= 11;
            if (inCenterCorridor) {
                blockBonus = ("HARD".equals(difficulty) ? 14.0 : ("MEDIUM".equals(difficulty) ? 7.0 : 2.0));
            }
        }

        // -------------------------------------------------------------
        // STRATEGY 4: Use the Center (Center highway vs lateral edges)
        // -------------------------------------------------------------
        double centerDistOld = Math.abs(fromC - 12);
        double centerDistNew = Math.abs(toC - 12);
        double centerProgress = centerDistOld - centerDistNew;
        double centerBonus = centerProgress * ("HARD".equals(difficulty) ? 4.5 : ("MEDIUM".equals(difficulty) ? 2.5 : 1.0));
        if ((toC <= 4 || toC >= 20) && toR >= 4 && toR <= 12) {
            centerBonus -= ("HARD".equals(difficulty) ? 22.0 : ("MEDIUM".equals(difficulty) ? 12.0 : 0.0));
        }

        // -------------------------------------------------------------
        // STRATEGY 5: Don't Leave Stragglers (Clear starting triangle)
        // -------------------------------------------------------------
        double stragglerBonus = 0;
        if (leavesHome) {
            int homePieces = 0;
            for (int[] p : startPositions) {
                if (botName.equals(board.getPiece(p[0], p[1]))) {
                    homePieces++;
                }
            }
            stragglerBonus += ("HARD".equals(difficulty) ? 30.0 : ("MEDIUM".equals(difficulty) ? 18.0 : 6.0));
            if (homePieces <= 3) {
                stragglerBonus += ("HARD".equals(difficulty) ? 30.0 : ("MEDIUM".equals(difficulty) ? 16.0 : 5.0));
            }
            if (startCorner == 0 && fromR == 0) {
                stragglerBonus += ("HARD".equals(difficulty) ? 25.0 : 12.0);
            } else if (startCorner == 3 && fromR == 16) {
                stragglerBonus += ("HARD".equals(difficulty) ? 25.0 : 12.0);
            }
        }

        double score;
        if ("EASY".equals(difficulty)) {
            score = forwardProgress * 8.0 + (isJump ? 4 : 0) + (entersTarget ? 30 : 0)
                    + chainBonus * 0.4 + centerBonus * 0.4 + stragglerBonus * 0.4
                    + (Math.random() * 8.0 - 4.0);
        } else if ("HARD".equals(difficulty)) {
            score = forwardProgress * 18.0 + (entersTarget ? 80 : 0)
                    + chainBonus + cohesionBonus + blockBonus + centerBonus + stragglerBonus;
        } else { // MEDIUM
            score = forwardProgress * 12.0 + (entersTarget ? 50 : 0)
                    + chainBonus + cohesionBonus + blockBonus + centerBonus + stragglerBonus
                    + Math.random() * 2.0;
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
        if (playerWon) {
            SoundEngine.playWin();
        } else {
            SoundEngine.playLose();
        }
        JDialog dialog = new JDialog(this, playerWon ? "Victory!" : "Game Over", true);
        dialog.setLayout(new BorderLayout());

        // Natural Water background panel with gentle bubbles and ocean bottom waves
        CandyWorldBackgroundPanel bgPanel = new CandyWorldBackgroundPanel();
        bgPanel.setLayout(new GridBagLayout());
        bgPanel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Glass pane for bubble bursts on button clicks
        BubbleOverlay dialogBubbles = new BubbleOverlay();
        dialog.setGlassPane(dialogBubbles);
        dialogBubbles.setVisible(true);

        // Confetti celebration particles when player won
        ConfettiOverlayPanel confetti = playerWon ? new ConfettiOverlayPanel() : null;

        // Card Panel with soft crystal ice-aqua gradient and bottom waves
        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(playerWon ? new Color(0x45, 0xC8, 0x5A, 180) : new Color(0x7D, 0xD3, 0xFC, 180), 2, true),
                BorderFactory.createEmptyBorder(24, 32, 24, 32)
        ));

        JLabel iconLabel = new JLabel(playerWon ? "🏆" : "♟");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, playerWon ? 48 : 52));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(iconLabel);

        card.add(Box.createVerticalStrut(8));

        String[] lines = titleAndMsg.split("\n\n");
        String headerText = lines[0];
        String subText = lines.length > 1 ? lines[1] : (playerWon ? "All 10 pieces reached the target!" : "Nice effort! Better luck next time.");

        JLabel titleLabel = new JLabel(playerWon ? "VICTORY!" : "GAME OVER");
        titleLabel.setFont(HERO_FONT);
        titleLabel.setForeground(playerWon ? new Color(0x1B, 0x7E, 0x48) : CANDY_RED);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLabel);

        card.add(Box.createVerticalStrut(4));

        // Rating stars: 4 stars for victory!
        JLabel starsLabel = new JLabel(playerWon ? "⭐  ⭐  ⭐  ⭐" : "⭐");
        starsLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
        starsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(starsLabel);

        if (!subText.isEmpty()) {
            card.add(Box.createVerticalStrut(8));
            JLabel msgLabel = new JLabel(subText);
            msgLabel.setFont(BODY_FONT);
            msgLabel.setForeground(TEXT);
            msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(msgLabel);
        }

        card.add(Box.createVerticalStrut(14));

        long elapsedSec = durationMillis / 1000;
        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        statsRow.setOpaque(false);
        statsRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel timeLabel = new JLabel(String.format("⏱ Time: %02d:%02d", elapsedSec / 60, elapsedSec % 60));
        timeLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        timeLabel.setForeground(new Color(0x02, 0x4B, 0x86));
        statsRow.add(timeLabel);

        JLabel movesLabel = new JLabel("♟ Moves: " + totalMovesInGame);
        movesLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        movesLabel.setForeground(new Color(0x02, 0x4B, 0x86));
        statsRow.add(movesLabel);

        card.add(statsRow);

        card.add(Box.createVerticalStrut(22));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        // PLAY AGAIN / REMATCH -> Green #45C85A
        String rematchText = (isAiMode || (currentRoomId != null && currentRoomPlayers.size() >= 2)) ? "🔄 REMATCH" : "▶ LOBBY";
        JButton playAgainBtn = createGameButton(rematchText, CANDY_GREEN, GREEN_HOVER, 155, 44);
        playAgainBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            bgPanel.stopTimer();
            SoundEngine.playRematch();
            if (isAiMode) {
                startAiGame(aiDifficulty);
            } else {
                if (currentRoomId != null && client != null && client.isConnected()) {
                    if (currentRoomPlayers.size() >= 2) {
                        client.send("REMATCH", currentRoomId);
                    } else {
                        client.send("LOBBY");
                        cardLayout.show(cards, LOBBY);
                    }
                } else {
                    cardLayout.show(cards, MAIN_MENU);
                }
            }
        });

        // MAIN MENU -> Cyan #20BFEF (Width 150 prevents 'MAIN MENU...' cutoff!)
        JButton menuBtn = createGameButton("🏠 MAIN MENU", CANDY_CYAN, CYAN_HOVER, 150, 42);
        menuBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            bgPanel.stopTimer();
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });

        // EXIT -> Red #F44336 (Width 110 fits comfortably)
        JButton exitBtn = createGameButton("🚪 EXIT", CANDY_RED, RED_HOVER, 110, 42);
        exitBtn.addActionListener(e -> {
            dialog.dispose();
            if (confetti != null) confetti.stop();
            bgPanel.stopTimer();
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });

        btnRow.add(playAgainBtn);
        btnRow.add(menuBtn);
        btnRow.add(exitBtn);
        card.add(btnRow);

        if (confetti != null) {
            confetti.setLayout(new GridBagLayout());
            confetti.add(card);
            bgPanel.add(confetti);
        } else {
            bgPanel.add(card);
        }

        dialog.getContentPane().add(bgPanel, BorderLayout.CENTER);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (confetti != null) confetti.stop();
                bgPanel.stopTimer();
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
            eastTurnBadgeLabel.setText("★ YOUR TURN");
            eastTurnBadgeLabel.setForeground(Color.WHITE);
            eastTurnBadgeLabel.setBackground(CANDY_GREEN);
            eastStatusNoticeLabel.setText("Select a marble to move");
        } else {
            eastTurnBadgeLabel.setText("• WAITING");
            eastTurnBadgeLabel.setForeground(CANDY_PURPLE);
            eastTurnBadgeLabel.setBackground(new Color(0xE0, 0xF2, 0xFE));
            if ("Computer".equals(activePlayer) || "AI".equals(activePlayer)) {
                eastStatusNoticeLabel.setText("Computer is planning...");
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

        if (isGameActive && !isGamePaused && gameStartTimeMillis > 0) {
            long elapsedSec = (System.currentTimeMillis() - gameStartTimeMillis) / 1000;
            eastMatchTimeLabel.setText(String.format("⏱ %02d:%02d", elapsedSec / 60, elapsedSec % 60));
        }
        eastMoveCountLabel.setText("♟ Moves: " + totalMovesInGame);
    }

    private void appendChatMessage(String sender, String message) {
        String displaySender = (myUsername != null && myUsername.equals(sender)) ? "You" : sender;
        if (!"You".equals(displaySender)) {
            SoundEngine.playChat();
        }
        String line = displaySender + ": " + message + "\n";
        currentChatLog.append(line);
        if (activeChatHistoryArea != null) {
            activeChatHistoryArea.append(line);
            activeChatHistoryArea.setCaretPosition(activeChatHistoryArea.getDocument().getLength());
        }
        setStatus("💬 " + displaySender + ": " + message);
    }

    private void triggerAiChatReply(String userText, int delayMs) {
        String reply = generateComputerChatReply(userText);
        Timer t = new Timer(delayMs, evt -> {
            ((Timer) evt.getSource()).stop();
            appendChatMessage("Computer", reply);
        });
        t.setRepeats(false);
        t.start();
    }

    public String generateComputerChatReply(String userMsg) {
        String raw = userMsg == null ? "" : userMsg.trim();
        String msg = raw.toLowerCase();
        String human = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";

        int myGoal = 0;
        int botGoal = 0;
        for (int slot = 0; slot < 6; slot++) {
            JPanel slotPanel = playerSlots[slot];
            if (slotPanel != null && slotPanel.getComponentCount() > 0 && slotPanel.getComponent(0) instanceof PlayerCardPanel) {
                PlayerCardPanel card = (PlayerCardPanel) slotPanel.getComponent(0);
                if (card.isLocalHuman) {
                    myGoal = card.goalCount;
                } else if ("Computer".equals(card.playerName) || "AI".equals(card.playerName)) {
                    botGoal = card.goalCount;
                }
            }
        }

        String candidate;
        if (msg.contains("how are you") || msg.contains("how r u") || msg.contains("whats up") || msg.contains("what's up")) {
            candidate = "I'm doing great and ready for Move #" + (totalMovesInGame + 1) + "! How is your game going?";
        } else if (msg.matches(".*\\b(hi|hello|hey|hii|helo|yo|sup|morning|evening|afternoon)\\b.*") || msg.equals("hi!")) {
            candidate = "Hello! Ready for a fun match on " + aiDifficulty + " difficulty. Good luck!";
        } else if (msg.contains("turn") || msg.contains("whose") || msg.contains("waiting")) {
            boolean myTurn = human.equals(currentActivePlayerName);
            candidate = myTurn
                    ? "It's YOUR turn right now (" + turnSecondsRemaining + "s left on the clock)."
                    : "It's " + (currentActivePlayerName.isBlank() ? "Computer" : currentActivePlayerName) + "'s turn right now!";
        } else if (msg.contains("score") || msg.contains("win") || msg.contains("goal") || msg.contains("progress") || msg.contains("ahead") || msg.contains("lead") || msg.contains("point")) {
            candidate = "Current score: You have " + myGoal + "/10 vs Computer " + botGoal + "/10 in the target corner (Moves: " + totalMovesInGame + ").";
        } else if (msg.contains("time") || msg.contains("timer") || msg.contains("clock") || msg.contains("pause")) {
            String mt = eastMatchTimeLabel.getText().replace("⏱", "").trim();
            candidate = isGamePaused
                    ? "The match is currently paused at " + mt + " (" + turnSecondsRemaining + "s left this turn)."
                    : "Match time is " + mt + " with " + turnSecondsRemaining + "s remaining on the current turn.";
        } else if (msg.contains("help") || msg.contains("hint") || msg.contains("rule") || msg.contains("how to")
                || msg.contains("stuck") || msg.contains("tip")
                || (msg.contains("jump") && (msg.contains("how") || msg.contains("can") || msg.contains("why") || msg.contains("?")))) {
            candidate = "Tip: Line up marbles diagonally to chain multi-jumps across the center, or click HINT below to spotlight a strong move!";
        } else if (msg.contains("easy") || msg.contains("medium") || msg.contains("hard") || msg.contains("tough") || msg.contains("smart") || msg.contains("difficulty") || msg.contains("bot")) {
            candidate = "I'm playing on " + aiDifficulty + " mode - keep watching the middle jump lanes!";
        } else if (msg.contains("gg") || msg.contains("good game")) {
            candidate = "Good game! You're making some sharp moves out there.";
        } else if (msg.contains("nice") || msg.contains("great") || msg.contains("awesome") || msg.contains("well played") || msg.equals("wp") || msg.contains("cool")) {
            candidate = "Thanks! Watching your formation closely too - your move!";
        } else if (msg.contains("wow") || msg.contains("omg") || msg.contains("amazing") || msg.contains("crazy")) {
            candidate = "Wait until you see the next jump chain!";
        } else if (msg.contains("hmm") || msg.contains("think")) {
            candidate = "Take your time planning your jump chain!";
        } else if (msg.contains("gl") || msg.contains("luck")) {
            candidate = "Good luck to you too! Let's see who finishes all 10 first.";
        } else if (msg.contains("thank") || msg.equals("ty") || msg.equals("thx")) {
            candidate = "You're welcome! Enjoy the match.";
        } else if (msg.contains("sorry") || msg.contains("oops") || msg.contains("mistake")) {
            candidate = "No worries - plenty of board left to make a comeback!";
        } else if (msg.contains("bye") || msg.contains("cya") || msg.contains("see you") || msg.contains("quit") || msg.contains("exit") || msg.contains("leave")) {
            candidate = "Thanks for playing! Hope we match again soon.";
        } else {
            String preview = raw.length() > 28 ? raw.substring(0, 28) + "..." : raw;
            String[] dynamicReplies = {
                    "Got your message (\"" + preview + "\")! Keep an eye on the center lanes at Move #" + totalMovesInGame + ".",
                    "Haha, \"" + preview + "\" - let's see who gets to 10/10 first (You: " + myGoal + ", Me: " + botGoal + ")!",
                    "I read \"" + preview + "\"! Planning my next step carefully on " + aiDifficulty + " mode.",
                    "Interesting point on \"" + preview + "\"! Ready whenever you play your next marble."
            };
            int idx = Math.abs(raw.hashCode() + totalMovesInGame) % dynamicReplies.length;
            candidate = dynamicReplies[idx];
            if (candidate.equals(lastComputerChatReply)) {
                candidate = dynamicReplies[(idx + 1) % dynamicReplies.length];
            }
        }

        if (candidate.equals(lastComputerChatReply)) {
            candidate = candidate + " (Move #" + totalMovesInGame + ")";
        }
        lastComputerChatReply = candidate;
        return candidate;
    }

    private void sendQuickEmote(String emote) {
        boolean isEmojiReaction = "👏".equals(emote) || "🔥".equals(emote)
                || "😮".equals(emote) || "🤔".equals(emote)
                || "👋".equals(emote) || "🏆".equals(emote);
        if (!isAiMode && currentRoomId != null && client != null && client.isConnected()) {
            client.send(isEmojiReaction ? "REACTION" : "CHAT", currentRoomId, emote);
            setStatus("Sent: " + emote);
        } else {
            if (isEmojiReaction) {
                SoundEngine.playReaction();
            }
            setStatus("Reaction: " + emote);
            appendChatMessage("You", emote);
            if (isAiMode && !isEmojiReaction) {
                triggerAiChatReply(emote, 700);
            }
        }
    }

    private void showChatDialog() {
        JDialog chatDialog = new JDialog(this, "Match Chat & Reactions", false);
        chatDialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel bg = new CandyWorldBackgroundPanel(new BorderLayout());
        bg.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        ChineseCheckersCardPanel content = new ChineseCheckersCardPanel();
        content.setLayout(new BorderLayout(8, 10));
        content.setPreferredSize(new Dimension(380, 430));
        content.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel chatHdr = new JLabel("💬  MATCH CHAT & REACTIONS");
        chatHdr.setFont(SECTION_FONT);
        chatHdr.setForeground(CANDY_PURPLE);
        content.add(chatHdr, BorderLayout.NORTH);

        JTextArea chatHistory = new JTextArea();
        chatHistory.setEditable(false);
        chatHistory.setLineWrap(true);
        chatHistory.setWrapStyleWord(true);
        chatHistory.setFont(new Font("SansSerif", Font.PLAIN, 13));
        chatHistory.setForeground(TEXT);
        chatHistory.setBackground(new Color(0xF5, 0xFB, 0xFF));
        chatHistory.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        if (isAiMode) {
            chatHistory.append("System: Playing against Computer.\n");
        } else {
            chatHistory.append("System: Connected to room " + currentRoomId + ".\n");
        }
        chatHistory.append(currentChatLog.toString());
        chatHistory.setCaretPosition(chatHistory.getDocument().getLength());
        activeChatHistoryArea = chatHistory;

        chatDialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                activeChatHistoryArea = null;
                bg.stopTimer();
            }
            @Override
            public void windowClosing(WindowEvent e) {
                activeChatHistoryArea = null;
                bg.stopTimer();
            }
        });

        JScrollPane scroll = new JScrollPane(chatHistory);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0x7D, 0xD3, 0xFC), 1, true));
        content.add(scroll, BorderLayout.CENTER);

        JPanel emotesBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 4));
        emotesBar.setOpaque(false);
        String[] quickies = {"GG!", "Nice!", "Wow!", "Hmm", "GL!", "Thanks", "Hi!"};
        for (String q : quickies) {
            JButton qb = new JButton(q) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Color fill = getModel().isPressed() ? new Color(0xBA, 0xE6, 0xFD)
                            : (getModel().isRollover() ? new Color(0xE0, 0xF2, 0xFE) : Color.WHITE);
                    g2.setColor(fill);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                    g2.setColor(new Color(0x7D, 0xD3, 0xFC));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            qb.setFont(new Font("SansSerif", Font.BOLD, 11));
            qb.setForeground(TEXT);
            qb.setMargin(new Insets(4, 9, 4, 9));
            qb.setFocusPainted(false);
            qb.setContentAreaFilled(false);
            qb.setBorderPainted(false);
            qb.setOpaque(false);
            qb.setCursor(new Cursor(Cursor.HAND_CURSOR));
            qb.addActionListener(e -> sendQuickEmote(q));
            emotesBar.add(qb);
        }

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        JTextField inputField = new JTextField();
        inputField.setFont(BODY_FONT);
        ThemedInputField styledInput = new ThemedInputField("💬", inputField);
        styledInput.setPreferredSize(new Dimension(240, 38));
        JButton sendBtn = createGameButton("SEND", CANDY_PURPLE, PURPLE_HOVER, 86, 38);

        ActionListener sendAction = e -> {
            String text = inputField.getText().trim();
            if (!text.isEmpty()) {
                inputField.setText("");
                if (!isAiMode && currentRoomId != null && client != null && client.isConnected()) {
                    client.send("CHAT", currentRoomId, text);
                } else if (isAiMode) {
                    appendChatMessage("You", text);
                    triggerAiChatReply(text, 600);
                } else {
                    appendChatMessage("You", text);
                }
            }
        };
        sendBtn.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        inputRow.add(styledInput, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        JPanel southBox = new JPanel(new BorderLayout(0, 6));
        southBox.setOpaque(false);
        southBox.add(emotesBar, BorderLayout.NORTH);
        southBox.add(inputRow, BorderLayout.SOUTH);
        content.add(southBox, BorderLayout.SOUTH);

        bg.add(content, BorderLayout.CENTER);
        chatDialog.setContentPane(bg);
        chatDialog.pack();
        chatDialog.setLocationRelativeTo(this);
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
                setStatus("Wait for Computer to finish its turn before asking for a hint.");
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

        // Freeze all match & turn timers while paused
        isGamePaused = true;
        pauseStartTimeMillis = System.currentTimeMillis();
        stopTurnTimer();
        if (totalGameTimer != null) {
            totalGameTimer.stop();
        }
        final boolean aiWasPending = isAiMode && (isAiThinking || (aiDelayTimer != null && aiDelayTimer.isRunning())
                || isComputerPlayer(currentActivePlayerName));
        cancelAiTask();
        boardPanel.setInteractive(false);
        setStatus("⏸ Game paused — time stopped.");

        final boolean[] deferredAction = {false};
        Runnable resumeGame = () -> {
            if (!isGameActive || !isGamePaused) return;
            long pausedDuration = Math.max(0, System.currentTimeMillis() - pauseStartTimeMillis);
            if (gameStartTimeMillis > 0) {
                gameStartTimeMillis += pausedDuration;
            }
            isGamePaused = false;
            pauseStartTimeMillis = 0;

            if (totalGameTimer != null) {
                totalGameTimer.start();
            } else {
                startTotalGameTimer();
            }
            resumeTurnTimerWithoutReset();

            String player = (myUsername != null && !myUsername.isBlank()) ? myUsername : "You";
            if (isAiMode && isComputerPlayer(currentActivePlayerName)) {
                if (aiWasPending) {
                    scheduleAiMove();
                }
            } else if (player.equals(currentActivePlayerName)) {
                boardPanel.setInteractive(true);
            }
            setStatus("▶ Game resumed.");
        };

        JDialog pauseDialog = new JDialog(this, "Game Paused", true);
        pauseDialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel bg = new CandyWorldBackgroundPanel(new GridBagLayout());
        bg.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        BubbleOverlay pauseBubbles = new BubbleOverlay();
        pauseDialog.setGlassPane(pauseBubbles);
        pauseBubbles.setVisible(true);

        ChineseCheckersCardPanel content = new ChineseCheckersCardPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setPreferredSize(new Dimension(300, 300));
        content.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

        JLabel icon = new JLabel("⏸");
        icon.setFont(new Font("SansSerif", Font.BOLD, 38));
        icon.setForeground(CANDY_PURPLE);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(icon);

        JLabel title = new JLabel("GAME PAUSED");
        title.setFont(TITLE_FONT);
        title.setForeground(TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(18));

        JButton resumeBtn = createGameButton("▶ RESUME", CANDY_GREEN, GREEN_HOVER, 195, 42);
        resumeBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        resumeBtn.addActionListener(e -> pauseDialog.dispose());
        content.add(resumeBtn);
        content.add(Box.createVerticalStrut(10));

        JButton settingsBtn = createGameButton("⚙ SETTINGS", CANDY_CYAN, CYAN_HOVER, 195, 42);
        settingsBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        settingsBtn.addActionListener(e -> {
            deferredAction[0] = true;
            pauseDialog.dispose();
            showSettingsDialog();
            resumeGame.run();
        });
        content.add(settingsBtn);
        content.add(Box.createVerticalStrut(10));

        JButton resignBtn = createGameButton("🏳 RESIGN / EXIT", CANDY_RED, RED_HOVER, 195, 42);
        resignBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        resignBtn.addActionListener(e -> {
            deferredAction[0] = true;
            pauseDialog.dispose();
            handlePlayerVoluntaryExit();
            if (isGameActive && isGamePaused) {
                resumeGame.run();
            }
        });
        content.add(resignBtn);

        pauseDialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                bg.stopTimer();
                if (!deferredAction[0]) {
                    resumeGame.run();
                }
            }
            @Override
            public void windowClosing(WindowEvent e) {
                if (!deferredAction[0]) {
                    resumeGame.run();
                }
            }
        });

        bg.add(content);
        pauseDialog.setContentPane(bg);
        pauseDialog.pack();
        pauseDialog.setResizable(false);
        pauseDialog.setLocationRelativeTo(this);
        pauseDialog.setVisible(true);
        if (!deferredAction[0] && isGamePaused) {
            resumeGame.run();
        }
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
        isGamePaused = false;
        pauseStartTimeMillis = 0;
        lastComputerChatReply = "";
        cancelAiTask();
        stopTurnTimer();
        if (totalGameTimer != null) {
            totalGameTimer.stop();
            totalGameTimer = null;
        }
        boardPanel.setInteractive(false);
        boardPanel.clearLastMove();
        currentChatLog.setLength(0);
        if (activeChatHistoryArea != null) {
            activeChatHistoryArea.setText("");
        }
    }

    // ------------------------------------------------------------------
    // EXIT CONFIRMATION & SAFE APPLICATION CLOSING
    // ------------------------------------------------------------------

    private boolean showExitConfirmationDialog() {
        JDialog dialog = new JDialog(this, "Exit Game?", true);
        dialog.setLayout(new BorderLayout());

        // Natural Water background panel with bottom waves
        CandyWorldBackgroundPanel bgPanel = new CandyWorldBackgroundPanel();
        bgPanel.setLayout(new GridBagLayout());
        bgPanel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Glass pane for button bubble bursts
        BubbleOverlay dialogBubbles = new BubbleOverlay();
        dialog.setGlassPane(dialogBubbles);
        dialogBubbles.setVisible(true);

        // Soft crystal ice-aqua card panel with bottom waves
        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel(540, 275);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x7D, 0xD3, 0xFC, 180), 2, true),
                BorderFactory.createEmptyBorder(22, 24, 22, 24)
        ));

        JLabel titleLbl = new JLabel("EXIT GAME?");
        titleLbl.setFont(TITLE_FONT);
        titleLbl.setForeground(CANDY_RED);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(14));

        JLabel msg1 = new JLabel("Are you sure you want to leave the current game?");
        msg1.setFont(BODY_FONT);
        msg1.setForeground(TEXT);
        msg1.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(msg1);

        card.add(Box.createVerticalStrut(8));

        JLabel msg2 = new JLabel("Leaving the game will forfeit the match.");
        msg2.setFont(new Font("SansSerif", Font.BOLD, 13));
        msg2.setForeground(CANDY_ORANGE);
        msg2.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(msg2);

        card.add(Box.createVerticalStrut(24));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        // CONTINUE PLAYING -> Green (Width 200 prevents 'CONTINUE PLAY...' cutoff!)
        JButton continueBtn = createGameButton("CONTINUE PLAYING", CANDY_GREEN, GREEN_HOVER, 200, 44);
        // LEAVE GAME -> Red (Width 160 fits comfortably)
        JButton exitBtn = createGameButton("LEAVE GAME", CANDY_RED, RED_HOVER, 160, 44);

        final boolean[] confirmed = {false};

        continueBtn.addActionListener(e -> {
            confirmed[0] = false;
            bgPanel.stopTimer();
            dialog.dispose();
        });

        exitBtn.addActionListener(e -> {
            confirmed[0] = true;
            bgPanel.stopTimer();
            dialog.dispose();
        });

        buttons.add(continueBtn);
        buttons.add(exitBtn);
        card.add(buttons);

        bgPanel.add(card);
        dialog.getContentPane().add(bgPanel, BorderLayout.CENTER);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                bgPanel.stopTimer();
            }
        });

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

        SoundEngine.shutdown();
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
        final boolean hideServerSection = isGameActive;

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(18, 26, 18, 26));
        card.setPreferredSize(new Dimension(580, hideServerSection ? 375 : 530));
        card.setMaximumSize(new Dimension(600, hideServerSection ? 390 : 540));

        // 1. Header with Star Logo, Title, Subtitle, and Marbles Bar
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(Component.CENTER_ALIGNMENT);

        StarLogoPanel logo = new StarLogoPanel(40);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(logo);
        header.add(Box.createVerticalStrut(6));

        JLabel titleLbl = new JLabel("⚙   GAME SETTINGS & OPTIONS", SwingConstants.CENTER);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 22));
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(titleLbl);
        header.add(Box.createVerticalStrut(2));

        JLabel subLbl = new JLabel(hideServerSection
                ? "Audio, Sound Effects & Volume"
                : "Audio, Server & Network Options", SwingConstants.CENTER);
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
        audioCard.setMaximumSize(new Dimension(530, 140));

        JLabel audioHdr = new JLabel("🔊   AUDIO & SOUND EFFECTS");
        audioHdr.setFont(SECTION_FONT);
        audioHdr.setForeground(CANDY_CYAN);
        audioHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        audioCard.add(audioHdr);
        audioCard.add(Box.createVerticalStrut(6));

        JCheckBox sfxBox = createThemedCheckBox("Sound Effects (SFX) & Move Chimes", soundFxEnabled);
        sfxBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        JCheckBox musicBox = createThemedCheckBox("Background Ambience & Music", musicEnabled);
        musicBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel volRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        volRow.setOpaque(false);
        volRow.setAlignmentX(Component.LEFT_ALIGNMENT);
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
        testSfxBtn.addActionListener(e -> SoundEngine.playTestChime(volSlider.getValue()));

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
        sections.add(Box.createVerticalStrut(hideServerSection ? 14 : 8));

        // ---- SECTION 2: SERVER & NETWORK (Hidden during active gameplay) ----
        final JTextField hField = hideServerSection ? null : new JTextField(lastHost, 10);
        final JTextField pField = hideServerSection ? null : new JTextField(String.valueOf(lastPort), 5);

        if (!hideServerSection) {
            JPanel connCard = cardPanel();
            connCard.setLayout(new BoxLayout(connCard, BoxLayout.Y_AXIS));
            connCard.setAlignmentX(Component.CENTER_ALIGNMENT);
            connCard.setMaximumSize(new Dimension(530, 140));

            JLabel connHdr = new JLabel("🌐   SERVER & NETWORK");
            connHdr.setFont(SECTION_FONT);
            connHdr.setForeground(CANDY_ORANGE);
            connHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
            connCard.add(connHdr);
            connCard.add(Box.createVerticalStrut(6));

            JPanel connInputs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            connInputs.setOpaque(false);
            connInputs.setAlignmentX(Component.LEFT_ALIGNMENT);

            ThemedInputField hostInput = new ThemedInputField("🌐", hField);
            hostInput.setPreferredSize(new Dimension(250, 36));

            ThemedInputField portInput = new ThemedInputField("🔌", pField);
            portInput.setPreferredSize(new Dimension(135, 36));

            connInputs.add(hostInput);
            connInputs.add(portInput);
            connCard.add(connInputs);
            connCard.add(Box.createVerticalStrut(6));

            JPanel connStatusRow = new JPanel(new BorderLayout());
            connStatusRow.setOpaque(false);
            connStatusRow.setAlignmentX(Component.LEFT_ALIGNMENT);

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
            sections.add(Box.createVerticalStrut(12));
        }

        card.add(sections);

        // ---- FOOTER ACTION BUTTONS ----
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton saveBtn = createGameButton("💾   SAVE SETTINGS", CANDY_GREEN, GREEN_HOVER, 210, 42);
        saveBtn.addActionListener(e -> {
            soundFxEnabled = sfxBox.isSelected();
            musicEnabled = musicBox.isSelected();
            audioVolume = volSlider.getValue();
            SoundEngine.configure(soundFxEnabled, musicEnabled, audioVolume);

            if (!hideServerSection && hField != null && pField != null) {
                String newHost = hField.getText().trim();
                try {
                    int newPort = Integer.parseInt(pField.getText().trim());
                    if (!newHost.isEmpty() && newPort > 0 && newPort <= 65535) {
                        lastHost = newHost;
                        lastPort = newPort;
                        hostField.setText(newHost);
                        portField.setText(String.valueOf(newPort));
                        saveServerEndpoint(newHost, newPort);
                        homeServerStatusBadge.setToolTipText("Server: " + lastHost + ":" + lastPort + " (Click to configure)");
                    }
                } catch (NumberFormatException ignored) {}
            }

            updateSettingsStatus();
            setStatus("Settings saved successfully.");
            if (parentDialog != null) {
                parentDialog.dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Settings have been successfully saved!", "Settings Saved", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        JButton resetBtn = createGameButton("🔄   DEFAULTS", SECONDARY_BTN, SECONDARY_BTN_HOVER, 145, 42);
        resetBtn.addActionListener(e -> {
            sfxBox.setSelected(true);
            musicBox.setSelected(false);
            volSlider.setValue(80);
            volPercentLabel.setText("80%");
            if (!hideServerSection && hField != null && pField != null) {
                hField.setText(DEFAULT_SERVER_HOST);
                pField.setText(String.valueOf(DEFAULT_SERVER_PORT));
            }
        });

        btnRow.add(saveBtn);
        btnRow.add(resetBtn);

        if (isDialog) {
            JButton closeBtn = createGameButton("✕   CLOSE", CANDY_CYAN, CYAN_HOVER, 125, 42);
            closeBtn.addActionListener(e -> parentDialog.dispose());
            btnRow.add(closeBtn);
        } else {
            JButton backBtn = createGameButton("←   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 155, 42);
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

    private JPanel createFieldLabelRow(String text, int maxWidth) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(maxWidth, 18));
        row.setMaximumSize(new Dimension(maxWidth, 18));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(MUTED);
        row.add(lbl);
        return row;
    }

    private JButton createAuthTabButton(String text, Color activeColor, java.util.function.BooleanSupplier isActive) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                boolean active = isActive.getAsBoolean();
                boolean hover = getModel().isRollover();
                if (active) {
                    g2.setColor(activeColor);
                    g2.fillRoundRect(0, 0, w, h, h, h);
                    g2.setColor(new Color(255, 255, 255, 60));
                    g2.fillRoundRect(4, 2, w - 8, h / 2 - 2, h / 2, h / 2);
                } else {
                    g2.setColor(hover ? SECONDARY_BTN_HOVER : SECONDARY_BTN);
                    g2.fillRoundRect(0, 0, w, h, h, h);
                    g2.setColor(new Color(0x7D, 0xD3, 0xFC, 190));
                    g2.setStroke(new BasicStroke(1.3f));
                    g2.drawRoundRect(1, 1, w - 3, h - 3, h - 2, h - 2);
                }
                g2.dispose();
                setForeground(active ? Color.WHITE : TEXT);
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setRolloverEnabled(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(156, 36));
        btn.setMaximumSize(new Dimension(156, 36));
        return btn;
    }

    private JPanel createInlineAvatarSelectorRow(int maxWidth) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(maxWidth, 40));
        row.setMaximumSize(new Dimension(maxWidth, 40));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Avatar DP:");
        title.setFont(new Font("SansSerif", Font.BOLD, 11));
        title.setForeground(MUTED);
        row.add(title);

        row.add(createInlineAvatarPill("Boy DP", AVATAR_BOY, row));
        row.add(createInlineAvatarPill("Lady DP", AVATAR_LADY, row));
        return row;
    }

    private JPanel createInlineAvatarPill(String label, String type, JPanel parentRow) {
        JPanel pill = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean selected = type.equals(currentAvatarType);
                int w = getWidth();
                int h = getHeight();
                Color accent = type.equals(AVATAR_LADY) ? new Color(0xEC, 0x48, 0x99) : CANDY_PURPLE;
                g2.setColor(selected ? (type.equals(AVATAR_LADY) ? new Color(0xFD, 0xF2, 0xF8) : new Color(0xE0, 0xF2, 0xFE)) : Color.WHITE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
                g2.setColor(selected ? accent : new Color(0xBA, 0xE6, 0xFD));
                g2.setStroke(new BasicStroke(selected ? 2.0f : 1.2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);
                g2.dispose();
            }
        };
        pill.setOpaque(false);
        pill.setPreferredSize(new Dimension(112, 34));
        pill.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel dpMini = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                drawAvatar(g2, 0, 0, 24, type);
                g2.dispose();
            }
        };
        dpMini.setPreferredSize(new Dimension(24, 24));
        dpMini.setOpaque(false);
        pill.add(dpMini);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(TEXT);
        pill.add(lbl);

        pill.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                saveAvatarType(type);
                BubbleOverlay.spawnBubbles(pill, 10);
                parentRow.repaint();
            }
        });
        registerAvatarComponent(pill);
        return pill;
    }

    private void showIdLoginDialog() {
        JDialog dialog = new JDialog(this, "Player ID & Account", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());
        activeIdDialog = dialog;

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        boolean isLoggedIn = (myUsername != null && !myUsername.isBlank());

        if (isLoggedIn) {
            card.setPreferredSize(new Dimension(460, 565));
            card.setMaximumSize(new Dimension(480, 585));
            card.setBorder(BorderFactory.createEmptyBorder(20, 28, 18, 28));

            JLabel titleLbl = new JLabel("PLAYER ID CARD");
            titleLbl.setFont(TITLE_FONT);
            titleLbl.setForeground(CANDY_PURPLE);
            titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(titleLbl);

            card.add(Box.createVerticalStrut(12));

            JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
            avatarRow.setOpaque(false);
            avatarRow.setMaximumSize(new Dimension(120, 60));
            avatarRow.add(new UserAvatarIcon(myUsername, 54));
            card.add(avatarRow);

            card.add(Box.createVerticalStrut(6));

            JLabel userLbl = new JLabel("@" + myUsername);
            userLbl.setFont(new Font("SansSerif", Font.BOLD, 20));
            userLbl.setForeground(TEXT);
            userLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(userLbl);

            card.add(Box.createVerticalStrut(4));

            JLabel statusBadge = new JLabel("● Verified Player ID");
            statusBadge.setFont(BODY_FONT);
            statusBadge.setForeground(CANDY_GREEN);
            statusBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(statusBadge);

            card.add(Box.createVerticalStrut(14));

            JPanel statsBox = new JPanel(new BorderLayout());
            statsBox.setBackground(new Color(0xEE, 0xF9, 0xFE));
            statsBox.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0x7D, 0xD3, 0xFC), 1, true),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)
            ));
            statsBox.setMaximumSize(new Dimension(360, 58));
            statsBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel statsLbl = new JLabel(formatMyStatsSummaryHtml(), SwingConstants.CENTER);
            statsLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
            statsLbl.setForeground(TEXT);
            activeProfileStatsLabel = statsLbl;
            statsBox.add(statsLbl, BorderLayout.CENTER);
            card.add(statsBox);

            if (client != null && client.isConnected()) {
                client.send("GET_STATS");
            }

            card.add(Box.createVerticalStrut(14));

            JButton lbBtn = createGameButton("🏆   LEADERBOARD", CANDY_YELLOW, YELLOW_HOVER, 260, 40);
            lbBtn.addActionListener(e -> showLeaderboardDialog());
            card.add(lbBtn);

            card.add(Box.createVerticalStrut(10));

            JButton setRecBtn = createGameButton("🛟   SECURITY QUESTION", CANDY_CYAN, CYAN_HOVER, 260, 40);
            setRecBtn.addActionListener(e -> showSetRecoveryQuestionDialog());
            card.add(setRecBtn);

            card.add(Box.createVerticalStrut(10));

            JButton logoutBtn = createGameButton("🚪   LOG OUT / SWITCH ID", CANDY_RED, RED_HOVER, 260, 42);
            logoutBtn.addActionListener(e -> {
                handleLogoutAction();
                currentGuestId = generateUniqueGuestId();
                updateHomeAccountHeader();
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Logged out. You are now playing as " + currentGuestId, "Logged Out", JOptionPane.INFORMATION_MESSAGE);
            });
            card.add(logoutBtn);

            card.add(Box.createVerticalStrut(10));

            JButton closeBtn = createGameButton("✕   CLOSE", CANDY_CYAN, CYAN_HOVER, 260, 38);
            closeBtn.addActionListener(e -> dialog.dispose());
            card.add(closeBtn);

        } else {
            card.setPreferredSize(new Dimension(470, 695));
            card.setMaximumSize(new Dimension(490, 720));
            card.setBorder(BorderFactory.createEmptyBorder(16, 28, 14, 28));

            JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
            headerRow.setOpaque(false);
            headerRow.add(new UserAvatarIcon(currentGuestId, 34));
            JLabel titleLbl = new JLabel("PLAYER ID & ACCOUNT");
            titleLbl.setFont(new Font("SansSerif", Font.BOLD, 20));
            titleLbl.setForeground(CANDY_PURPLE);
            headerRow.add(titleLbl);
            card.add(headerRow);

            card.add(Box.createVerticalStrut(4));

            JLabel guestNotice = new JLabel("Playing as " + (currentGuestId != null ? currentGuestId : "Guest") + " (Guest Mode)");
            guestNotice.setFont(BODY_FONT);
            guestNotice.setForeground(MUTED);
            guestNotice.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(guestNotice);

            card.add(Box.createVerticalStrut(12));

            final boolean[] loginTabSelected = { true };
            JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
            tabRow.setOpaque(false);

            JButton loginTabBtn = createAuthTabButton("🔑   LOG IN", CANDY_PURPLE, () -> loginTabSelected[0]);
            JButton createTabBtn = createAuthTabButton("✨   CREATE ID", CANDY_GREEN, () -> !loginTabSelected[0]);
            tabRow.add(loginTabBtn);
            tabRow.add(createTabBtn);
            card.add(tabRow);

            card.add(Box.createVerticalStrut(12));

            JPanel formContainer = new JPanel(new CardLayout());
            formContainer.setOpaque(false);

            // 1. LOGIN FORM
            JPanel loginForm = new JPanel();
            loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));
            loginForm.setOpaque(false);

            JTextField dlgLoginUser = new JTextField(loadLastUsername(), 15);
            ThemedInputField loginUserInput = new ThemedInputField("👤", dlgLoginUser);
            loginUserInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPasswordField dlgLoginPass = new JPasswordField(15);
            ThemedInputField loginPassInput = new ThemedInputField("🔒", dlgLoginPass);
            loginPassInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPanel loginShowRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            loginShowRow.setOpaque(false);
            loginShowRow.setMaximumSize(new Dimension(330, 24));
            loginShowRow.setAlignmentX(Component.CENTER_ALIGNMENT);
            JCheckBox dlgLoginShowPass = new JCheckBox("Show Password");
            dlgLoginShowPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
            dlgLoginShowPass.setForeground(MUTED);
            dlgLoginShowPass.setOpaque(false);
            dlgLoginShowPass.setFocusPainted(false);
            final char loginEcho = dlgLoginPass.getEchoChar();
            dlgLoginShowPass.addActionListener(e ->
                    dlgLoginPass.setEchoChar(dlgLoginShowPass.isSelected() ? (char) 0 : loginEcho));
            loginShowRow.add(dlgLoginShowPass);

            loginForm.add(createFieldLabelRow("Username (3-20: A-Z, 0-9, _)", 330));
            loginForm.add(loginUserInput);
            loginForm.add(Box.createVerticalStrut(8));
            loginForm.add(createFieldLabelRow("Password (min 4 characters)", 330));
            loginForm.add(loginPassInput);
            loginForm.add(Box.createVerticalStrut(4));
            loginForm.add(loginShowRow);
            loginForm.add(Box.createVerticalStrut(14));

            JButton submitLoginBtn = createGameButton("🔑   LOG IN", CANDY_PURPLE, PURPLE_HOVER, 330, 42);
            loginForm.add(submitLoginBtn);

            loginForm.add(Box.createVerticalStrut(8));

            JButton forgotLoginBtn = createGameButton("🛟   RECOVER ID / PASSWORD", CANDY_YELLOW, YELLOW_HOVER, 330, 36);
            forgotLoginBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            forgotLoginBtn.addActionListener(e -> showRecoveryDialog(dlgLoginUser.getText().trim(), dlgLoginUser));
            loginForm.add(forgotLoginBtn);

            // 2. CREATE ID FORM
            JPanel regForm = new JPanel();
            regForm.setLayout(new BoxLayout(regForm, BoxLayout.Y_AXIS));
            regForm.setOpaque(false);

            JTextField dlgRegUser = new JTextField(15);
            ThemedInputField regUserInput = new ThemedInputField("👤", dlgRegUser);
            regUserInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPasswordField dlgRegPass = new JPasswordField(15);
            ThemedInputField regPassInput = new ThemedInputField("🔒", dlgRegPass);
            regPassInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPasswordField dlgRegConfirm = new JPasswordField(15);
            ThemedInputField regConfirmInput = new ThemedInputField("🔒", dlgRegConfirm);
            regConfirmInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JComboBox<String> dlgRegQBox = new JComboBox<>(SECURITY_QUESTIONS);
            dlgRegQBox.setMaximumSize(new Dimension(330, 32));
            dlgRegQBox.setAlignmentX(Component.CENTER_ALIGNMENT);
            JTextField dlgRegCustomQ = new JTextField(15);
            ThemedInputField regCustomQInput = new ThemedInputField("❓", dlgRegCustomQ);
            regCustomQInput.setAlignmentX(Component.CENTER_ALIGNMENT);
            regCustomQInput.setVisible(false);
            dlgRegQBox.addActionListener(e -> {
                boolean isCustom = "Custom question...".equals(dlgRegQBox.getSelectedItem());
                regCustomQInput.setVisible(isCustom);
                regForm.revalidate();
                regForm.repaint();
            });
            JTextField dlgRegAns = new JTextField(15);
            ThemedInputField regAnsInput = new ThemedInputField("🔑", dlgRegAns);
            regAnsInput.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPanel regShowRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            regShowRow.setOpaque(false);
            regShowRow.setMaximumSize(new Dimension(330, 24));
            regShowRow.setAlignmentX(Component.CENTER_ALIGNMENT);
            JCheckBox dlgRegShowPass = new JCheckBox("Show Password");
            dlgRegShowPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
            dlgRegShowPass.setForeground(MUTED);
            dlgRegShowPass.setOpaque(false);
            dlgRegShowPass.setFocusPainted(false);
            final char regEcho = dlgRegPass.getEchoChar();
            dlgRegShowPass.addActionListener(e -> {
                char echo = dlgRegShowPass.isSelected() ? (char) 0 : regEcho;
                dlgRegPass.setEchoChar(echo);
                dlgRegConfirm.setEchoChar(echo);
            });
            regShowRow.add(dlgRegShowPass);

            regForm.add(createFieldLabelRow("Username (3-20: A-Z, 0-9, _)", 330));
            regForm.add(regUserInput);
            regForm.add(Box.createVerticalStrut(4));
            regForm.add(createFieldLabelRow("Password (min 4 chars, no '|')", 330));
            regForm.add(regPassInput);
            regForm.add(Box.createVerticalStrut(4));
            regForm.add(createFieldLabelRow("Confirm Password", 330));
            regForm.add(regConfirmInput);
            regForm.add(Box.createVerticalStrut(2));
            regForm.add(regShowRow);
            regForm.add(Box.createVerticalStrut(4));
            regForm.add(createFieldLabelRow("Security Question (for Recovery)", 330));
            regForm.add(dlgRegQBox);
            regForm.add(Box.createVerticalStrut(4));
            regForm.add(regCustomQInput);
            regForm.add(createFieldLabelRow("Security Answer (case-insensitive)", 330));
            regForm.add(regAnsInput);
            regForm.add(Box.createVerticalStrut(4));
            regForm.add(createInlineAvatarSelectorRow(330));
            regForm.add(Box.createVerticalStrut(8));

            JButton submitRegBtn = createGameButton("✨   CREATE ID", CANDY_GREEN, GREEN_HOVER, 330, 42);
            regForm.add(submitRegBtn);

            formContainer.add(loginForm, "LOGIN");
            formContainer.add(regForm, "REGISTER");
            card.add(formContainer);

            JLabel statusMsg = new JLabel(" ");
            statusMsg.setFont(new Font("SansSerif", Font.BOLD, 12));
            statusMsg.setForeground(CANDY_RED);
            statusMsg.setAlignmentX(Component.CENTER_ALIGNMENT);
            activeIdStatusLabel = statusMsg;
            card.add(Box.createVerticalStrut(6));
            card.add(statusMsg);

            card.add(Box.createVerticalStrut(6));

            JButton guestBtn = createGameButton("🎮   CONTINUE AS GUEST", SECONDARY_BTN, SECONDARY_BTN_HOVER, 330, 36);
            guestBtn.addActionListener(e -> dialog.dispose());
            card.add(guestBtn);

            activeAuthResetUi = () -> {
                submitLoginBtn.setEnabled(true);
                submitLoginBtn.setText("🔑   LOG IN");
                submitRegBtn.setEnabled(true);
                submitRegBtn.setText("✨   CREATE ID");
            };

            CardLayout cl = (CardLayout) formContainer.getLayout();

            loginTabBtn.addActionListener(e -> {
                loginTabSelected[0] = true;
                if (dlgLoginUser.getText().trim().isEmpty() && !dlgRegUser.getText().trim().isEmpty()) {
                    dlgLoginUser.setText(dlgRegUser.getText().trim());
                }
                cl.show(formContainer, "LOGIN");
                statusMsg.setText(" ");
                tabRow.repaint();
            });

            createTabBtn.addActionListener(e -> {
                loginTabSelected[0] = false;
                if (dlgRegUser.getText().trim().isEmpty() && !dlgLoginUser.getText().trim().isEmpty()) {
                    dlgRegUser.setText(dlgLoginUser.getText().trim());
                }
                cl.show(formContainer, "REGISTER");
                statusMsg.setText(" ");
                tabRow.repaint();
            });

            submitLoginBtn.addActionListener(e -> {
                String u = dlgLoginUser.getText().trim();
                String p = new String(dlgLoginPass.getPassword());
                if (u.isEmpty() || p.isEmpty()) {
                    statusMsg.setText("Username and password are required.");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                submitLoginBtn.setEnabled(false);
                submitLoginBtn.setText("CONNECTING...");
                statusMsg.setText("Connecting to server...");
                statusMsg.setForeground(CANDY_CYAN);
                authReturnScreen = MAIN_MENU;
                connectSocketAsync(lastHost, lastPort, () -> {
                    client.send("LOGIN", u, p);
                }, err -> {
                    resetAuthButtons();
                    statusMsg.setText("Server offline at " + lastHost + ":" + lastPort);
                    statusMsg.setForeground(CANDY_RED);
                });
            });
            dlgLoginUser.addActionListener(e -> submitLoginBtn.doClick());
            dlgLoginPass.addActionListener(e -> submitLoginBtn.doClick());

            submitRegBtn.addActionListener(e -> {
                String u = dlgRegUser.getText().trim();
                String p = new String(dlgRegPass.getPassword());
                String c = new String(dlgRegConfirm.getPassword());
                String q = "Custom question...".equals(dlgRegQBox.getSelectedItem())
                        ? dlgRegCustomQ.getText().trim()
                        : String.valueOf(dlgRegQBox.getSelectedItem()).trim();
                String a = dlgRegAns.getText().trim();
                if (!server.authentication.AuthManager.isValidUsername(u)) {
                    statusMsg.setText("Username must be 3-20 letters, digits, or _.");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                if (p.length() < 4) {
                    statusMsg.setText("Password must be at least 4 characters.");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                if (p.contains("|")) {
                    statusMsg.setText("Password cannot contain '|'.");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                if (!p.equals(c)) {
                    statusMsg.setText("Passwords do not match.");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                if (!server.authentication.AuthManager.isValidRecoveryQuestion(q)) {
                    statusMsg.setText("Security question must be 4-120 chars (no '|').");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                if (!server.authentication.AuthManager.isValidRecoveryAnswer(a)) {
                    statusMsg.setText("Security answer must be 2-100 chars (no '|').");
                    statusMsg.setForeground(CANDY_RED);
                    return;
                }
                submitRegBtn.setEnabled(false);
                submitRegBtn.setText("CREATING ID...");
                statusMsg.setText("Creating ID...");
                statusMsg.setForeground(CANDY_CYAN);
                authReturnScreen = MAIN_MENU;
                connectSocketAsync(lastHost, lastPort, () -> {
                    pendingGuestUsername = u;
                    pendingGuestPassword = p;
                    client.send("REGISTER", u, p, q, a);
                }, err -> {
                    resetAuthButtons();
                    pendingGuestUsername = null;
                    pendingGuestPassword = null;
                    statusMsg.setText("Server offline at " + lastHost + ":" + lastPort);
                    statusMsg.setForeground(CANDY_RED);
                });
            });
            dlgRegUser.addActionListener(e -> submitRegBtn.doClick());
            dlgRegPass.addActionListener(e -> submitRegBtn.doClick());
            dlgRegConfirm.addActionListener(e -> submitRegBtn.doClick());
        }

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                activeIdDialog = null;
                activeIdStatusLabel = null;
                activeAuthResetUi = null;
                activeProfileStatsLabel = null;
            }
        });

        root.add(card);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showRecoveryDialog(String prefillUser, JTextField loginTargetField) {
        JDialog dialog = new JDialog(this, "Account & Password Recovery", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(470, 585));
        card.setMaximumSize(new Dimension(490, 610));
        card.setBorder(BorderFactory.createEmptyBorder(18, 28, 16, 28));

        JLabel title = new JLabel("ACCOUNT & PASSWORD RECOVERY");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("Answer your security question to reset password or find your ID");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(10));

        final boolean[] resetTabSelected = { true };
        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        tabRow.setOpaque(false);
        JButton resetTabBtn = createAuthTabButton("🔒  RESET PASSWORD", CANDY_PURPLE, () -> resetTabSelected[0]);
        JButton acctTabBtn = createAuthTabButton("👤  RECOVER ACCOUNT", CANDY_YELLOW, () -> !resetTabSelected[0]);
        tabRow.add(resetTabBtn);
        tabRow.add(acctTabBtn);
        card.add(tabRow);
        card.add(Box.createVerticalStrut(10));

        JPanel container = new JPanel(new CardLayout());
        container.setOpaque(false);

        // --- Tab 1: Reset Password ---
        JPanel passPanel = new JPanel();
        passPanel.setLayout(new BoxLayout(passPanel, BoxLayout.Y_AXIS));
        passPanel.setOpaque(false);

        JTextField userField = new JTextField(prefillUser != null ? prefillUser : "", 15);
        ThemedInputField userInput = new ThemedInputField("👤", userField);
        userInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton askBtn = createGameButton("🔍   GET SECURITY QUESTION", CANDY_CYAN, CYAN_HOVER, 330, 36);

        JLabel questionBox = new JLabel("Question: (enter username and click above)", SwingConstants.CENTER);
        questionBox.setFont(new Font("SansSerif", Font.BOLD, 12));
        questionBox.setForeground(TEXT);
        questionBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        questionBox.setMaximumSize(new Dimension(340, 34));

        JTextField ansField = new JTextField(15);
        ThemedInputField ansInput = new ThemedInputField("🔑", ansField);
        ansInput.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPasswordField newPassField = new JPasswordField(15);
        ThemedInputField newPassInput = new ThemedInputField("🔒", newPassField);
        newPassInput.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPasswordField confirmNewField = new JPasswordField(15);
        ThemedInputField confirmNewInput = new ThemedInputField("🔒", confirmNewField);
        confirmNewInput.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton resetBtn = createGameButton("🔒   RESET PASSWORD", CANDY_GREEN, GREEN_HOVER, 330, 40);
        resetBtn.setEnabled(false);

        passPanel.add(createFieldLabelRow("Username", 330));
        passPanel.add(userInput);
        passPanel.add(Box.createVerticalStrut(6));
        passPanel.add(askBtn);
        passPanel.add(Box.createVerticalStrut(6));
        passPanel.add(questionBox);
        passPanel.add(Box.createVerticalStrut(4));
        passPanel.add(createFieldLabelRow("Security Answer", 330));
        passPanel.add(ansInput);
        passPanel.add(Box.createVerticalStrut(4));
        passPanel.add(createFieldLabelRow("New Password (min 4 chars)", 330));
        passPanel.add(newPassInput);
        passPanel.add(Box.createVerticalStrut(4));
        passPanel.add(createFieldLabelRow("Confirm New Password", 330));
        passPanel.add(confirmNewInput);
        passPanel.add(Box.createVerticalStrut(10));
        passPanel.add(resetBtn);

        // --- Tab 2: Recover Account (Find Username) ---
        JPanel acctPanel = new JPanel();
        acctPanel.setLayout(new BoxLayout(acctPanel, BoxLayout.Y_AXIS));
        acctPanel.setOpaque(false);

        JComboBox<String> qBox = new JComboBox<>(SECURITY_QUESTIONS);
        qBox.setMaximumSize(new Dimension(330, 32));
        qBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField customQField = new JTextField(15);
        ThemedInputField customQInput = new ThemedInputField("❓", customQField);
        customQInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        customQInput.setVisible(false);
        qBox.addActionListener(e -> {
            customQInput.setVisible("Custom question...".equals(qBox.getSelectedItem()));
            acctPanel.revalidate();
            acctPanel.repaint();
        });

        JTextField acctAnsField = new JTextField(15);
        ThemedInputField acctAnsInput = new ThemedInputField("🔑", acctAnsField);
        acctAnsInput.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton findAcctBtn = createGameButton("🔎   RECOVER ACCOUNT", CANDY_YELLOW, YELLOW_HOVER, 330, 40);
        JLabel foundUserLbl = new JLabel(" ", SwingConstants.CENTER);
        foundUserLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        foundUserLbl.setForeground(CANDY_GREEN);
        foundUserLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton useRecoveredBtn = createGameButton("🔑   USE THIS ID TO LOG IN", CANDY_PURPLE, PURPLE_HOVER, 330, 36);
        useRecoveredBtn.setVisible(false);

        acctPanel.add(createFieldLabelRow("Security Question You Set", 330));
        acctPanel.add(qBox);
        acctPanel.add(Box.createVerticalStrut(4));
        acctPanel.add(customQInput);
        acctPanel.add(createFieldLabelRow("Security Answer", 330));
        acctPanel.add(acctAnsInput);
        acctPanel.add(Box.createVerticalStrut(12));
        acctPanel.add(findAcctBtn);
        acctPanel.add(Box.createVerticalStrut(12));
        acctPanel.add(foundUserLbl);
        acctPanel.add(Box.createVerticalStrut(8));
        acctPanel.add(useRecoveredBtn);

        container.add(passPanel, "PASS");
        container.add(acctPanel, "ACCT");
        card.add(container);

        JLabel statusLbl = new JLabel(" ");
        statusLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLbl.setForeground(CANDY_RED);
        statusLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(Box.createVerticalStrut(8));
        card.add(statusLbl);

        card.add(Box.createVerticalStrut(6));
        JButton closeBtn = createGameButton("✕   CLOSE", SECONDARY_BTN, SECONDARY_BTN_HOVER, 330, 34);
        closeBtn.addActionListener(e -> dialog.dispose());
        card.add(closeBtn);

        CardLayout cl = (CardLayout) container.getLayout();
        resetTabBtn.addActionListener(e -> {
            resetTabSelected[0] = true;
            cl.show(container, "PASS");
            statusLbl.setText(" ");
            tabRow.repaint();
        });
        acctTabBtn.addActionListener(e -> {
            resetTabSelected[0] = false;
            cl.show(container, "ACCT");
            statusLbl.setText(" ");
            tabRow.repaint();
        });

        final String[] recoveredUserHolder = { null };
        activeRecoveryHandler = parts -> {
            String c = parts[0].toUpperCase();
            switch (c) {
                case "RECOVERY_QUESTION":
                    userField.setText(arg(parts, 1));
                    questionBox.setText("<html><body style='width:290px;text-align:center'>Q: " + arg(parts, 2) + "</body></html>");
                    resetBtn.setEnabled(true);
                    statusLbl.setForeground(CANDY_CYAN);
                    statusLbl.setText("Answer the question and set a new password.");
                    break;
                case "RECOVERY_QUESTION_FAILED":
                    resetBtn.setEnabled(false);
                    statusLbl.setForeground(CANDY_RED);
                    statusLbl.setText(arg(parts, 1));
                    break;
                case "RECOVER_PASSWORD_SUCCESS": {
                    String u = arg(parts, 1);
                    if (loginTargetField != null) loginTargetField.setText(u);
                    loginUserField.setText(u);
                    statusLbl.setForeground(CANDY_GREEN);
                    statusLbl.setText("✓ Password updated for @" + u + "! You can log in now.");
                    JOptionPane.showMessageDialog(dialog, "Password updated for @" + u + "!\nYou can now log in with your new password.", "Password Recovered", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose();
                    break;
                }
                case "RECOVER_PASSWORD_FAILED":
                    statusLbl.setForeground(CANDY_RED);
                    statusLbl.setText(arg(parts, 1));
                    break;
                case "RECOVER_ACCOUNT_SUCCESS": {
                    String raw = arg(parts, 1);
                    String first = raw.contains(",") ? raw.substring(0, raw.indexOf(',')) : raw;
                    recoveredUserHolder[0] = first;
                    foundUserLbl.setText("Found Account: @" + raw.replace(",", ", @"));
                    useRecoveredBtn.setVisible(true);
                    statusLbl.setForeground(CANDY_GREEN);
                    statusLbl.setText("✓ Account recovered!");
                    break;
                }
                case "RECOVER_ACCOUNT_FAILED":
                    useRecoveredBtn.setVisible(false);
                    foundUserLbl.setText(" ");
                    statusLbl.setForeground(CANDY_RED);
                    statusLbl.setText(arg(parts, 1));
                    break;
                default:
                    break;
            }
        };

        askBtn.addActionListener(e -> {
            String u = userField.getText().trim();
            if (u.isEmpty()) {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Enter your username first.");
                return;
            }
            statusLbl.setForeground(CANDY_CYAN);
            statusLbl.setText("Fetching security question...");
            connectSocketAsync(lastHost, lastPort, () -> client.send("GET_RECOVERY_QUESTION", u), err -> {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Server offline at " + lastHost + ":" + lastPort);
            });
        });

        resetBtn.addActionListener(e -> {
            String u = userField.getText().trim();
            String a = ansField.getText().trim();
            String np = new String(newPassField.getPassword());
            String cp = new String(confirmNewField.getPassword());
            if (!server.authentication.AuthManager.isValidRecoveryAnswer(a)) {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Enter your security answer.");
                return;
            }
            if (!server.authentication.AuthManager.isValidPassword(np)) {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("New password must be 4+ chars (no '|').");
                return;
            }
            if (!np.equals(cp)) {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("New passwords do not match.");
                return;
            }
            statusLbl.setForeground(CANDY_CYAN);
            statusLbl.setText("Resetting password...");
            connectSocketAsync(lastHost, lastPort, () -> client.send("RECOVER_PASSWORD", u, a, np), err -> {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Server offline.");
            });
        });

        findAcctBtn.addActionListener(e -> {
            String q = "Custom question...".equals(qBox.getSelectedItem())
                    ? customQField.getText().trim()
                    : String.valueOf(qBox.getSelectedItem()).trim();
            String a = acctAnsField.getText().trim();
            if (!server.authentication.AuthManager.isValidRecoveryQuestion(q)
                    || !server.authentication.AuthManager.isValidRecoveryAnswer(a)) {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Enter a valid security question and answer.");
                return;
            }
            statusLbl.setForeground(CANDY_CYAN);
            statusLbl.setText("Searching matching account...");
            connectSocketAsync(lastHost, lastPort, () -> client.send("RECOVER_ACCOUNT", q, a), err -> {
                statusLbl.setForeground(CANDY_RED);
                statusLbl.setText("Server offline.");
            });
        });

        useRecoveredBtn.addActionListener(e -> {
            if (recoveredUserHolder[0] != null) {
                if (loginTargetField != null) loginTargetField.setText(recoveredUserHolder[0]);
                loginUserField.setText(recoveredUserHolder[0]);
            }
            dialog.dispose();
        });

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                activeRecoveryHandler = null;
            }
        });

        root.add(card);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showSetRecoveryQuestionDialog() {
        if (myUsername == null || myUsername.isBlank()) return;
        JDialog dialog = new JDialog(this, "Set Security Question", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(440, 360));
        card.setMaximumSize(new Dimension(460, 380));
        card.setBorder(BorderFactory.createEmptyBorder(18, 26, 16, 26));

        JLabel title = new JLabel("SECURITY QUESTION");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(6));

        JLabel currentLbl = new JLabel("Checking current question...", SwingConstants.CENTER);
        currentLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        currentLbl.setForeground(MUTED);
        currentLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(currentLbl);
        card.add(Box.createVerticalStrut(10));

        JComboBox<String> qBox = new JComboBox<>(SECURITY_QUESTIONS);
        qBox.setMaximumSize(new Dimension(330, 32));
        qBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField customQField = new JTextField(15);
        ThemedInputField customQInput = new ThemedInputField("❓", customQField);
        customQInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        customQInput.setVisible(false);
        qBox.addActionListener(e -> {
            customQInput.setVisible("Custom question...".equals(qBox.getSelectedItem()));
            card.revalidate();
            card.repaint();
        });

        JTextField ansField = new JTextField(15);
        ThemedInputField ansInput = new ThemedInputField("🔑", ansField);
        ansInput.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msgLbl = new JLabel(" ");
        msgLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        msgLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton saveBtn = createGameButton("💾   SAVE QUESTION", CANDY_GREEN, GREEN_HOVER, 330, 40);
        JButton closeBtn = createGameButton("✕   CLOSE", SECONDARY_BTN, SECONDARY_BTN_HOVER, 330, 34);
        closeBtn.addActionListener(e -> dialog.dispose());

        card.add(qBox);
        card.add(Box.createVerticalStrut(6));
        card.add(customQInput);
        card.add(createFieldLabelRow("Security Answer (case-insensitive)", 330));
        card.add(ansInput);
        card.add(Box.createVerticalStrut(8));
        card.add(msgLbl);
        card.add(Box.createVerticalStrut(8));
        card.add(saveBtn);
        card.add(Box.createVerticalStrut(6));
        card.add(closeBtn);

        activeRecoveryHandler = parts -> {
            String c = parts[0].toUpperCase();
            if ("RECOVERY_QUESTION".equals(c)) {
                currentLbl.setText("Current: " + arg(parts, 2));
            } else if ("RECOVERY_QUESTION_FAILED".equals(c)) {
                currentLbl.setText("No recovery question set yet.");
            } else if ("SET_RECOVERY_SUCCESS".equals(c)) {
                msgLbl.setForeground(CANDY_GREEN);
                msgLbl.setText("✓ Security question saved!");
                currentLbl.setText("Current: " + arg(parts, 1));
                ansField.setText("");
            } else if ("SET_RECOVERY_FAILED".equals(c)) {
                msgLbl.setForeground(CANDY_RED);
                msgLbl.setText(arg(parts, 1));
            }
        };

        saveBtn.addActionListener(e -> {
            String q = "Custom question...".equals(qBox.getSelectedItem())
                    ? customQField.getText().trim()
                    : String.valueOf(qBox.getSelectedItem()).trim();
            String a = ansField.getText().trim();
            if (!server.authentication.AuthManager.isValidRecoveryQuestion(q)
                    || !server.authentication.AuthManager.isValidRecoveryAnswer(a)) {
                msgLbl.setForeground(CANDY_RED);
                msgLbl.setText("Question (4+ chars) & answer (2+ chars) required.");
                return;
            }
            if (client != null && client.isConnected()) {
                client.send("SET_RECOVERY", q, a);
            }
        });

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                activeRecoveryHandler = null;
            }
        });

        if (client != null && client.isConnected()) {
            client.send("GET_RECOVERY_QUESTION", myUsername);
        }

        root.add(card);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showAvatarProfileDialog() {
        JDialog dialog = new JDialog(this, "Player Profile & Avatar DP", true);
        dialog.setLayout(new BorderLayout());

        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(480, 465));
        card.setMaximumSize(new Dimension(500, 485));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel titleLbl = new JLabel("CHOOSE YOUR AVATAR DP");
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 22));
        titleLbl.setForeground(CANDY_PURPLE);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(4));

        JLabel subLbl = new JLabel("Select Boy or Lady DP for your player profile");
        subLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subLbl.setForeground(MUTED);
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subLbl);

        card.add(Box.createVerticalStrut(18));

        JPanel cardsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        cardsRow.setOpaque(false);

        Runnable refreshCards = () -> {
            cardsRow.removeAll();
            cardsRow.add(createAvatarSelectionCard(AVATAR_BOY, "Boy Avatar", 80, dialog));
            cardsRow.add(createAvatarSelectionCard(AVATAR_LADY, "Lady Avatar", 80, dialog));
            cardsRow.revalidate();
            cardsRow.repaint();
        };

        refreshCards.run();
        card.add(cardsRow);

        card.add(Box.createVerticalStrut(18));

        // Player ID row
        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        idRow.setOpaque(false);
        boolean hasAccount = (myUsername != null && !myUsername.isBlank());
        String displayId = hasAccount ? "@" + myUsername : (currentGuestId != null ? currentGuestId : "Guest");
        JLabel idLbl = new JLabel(hasAccount
                ? ("Your Player ID: " + displayId)
                : ("Guest ID: " + displayId + "  •  Guest Mode"));
        idLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        idLbl.setForeground(TEXT);
        idRow.add(idLbl);
        card.add(idRow);

        card.add(Box.createVerticalStrut(14));

        // Buttons: During an active game as a guest, show Guest Mode status without Login/Register prompts
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);

        if (!isGameActive || hasAccount) {
            JButton switchIdBtn = createGameButton("👤   LOGIN / CREATE ID", SECONDARY_BTN, SECONDARY_BTN_HOVER, 200, 40);
            switchIdBtn.addActionListener(e -> {
                dialog.dispose();
                showIdLoginDialog();
            });
            btnRow.add(switchIdBtn);
        }

        JButton doneBtn = createGameButton("✓   DONE", CANDY_CYAN, CYAN_HOVER, 130, 40);
        doneBtn.addActionListener(e -> dialog.dispose());
        btnRow.add(doneBtn);
        card.add(btnRow);

        root.add(card);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createAvatarSelectionCard(String type, String label, int dpSize, JDialog dialog) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean isSelected = type.equals(currentAvatarType);
                int w = getWidth();
                int h = getHeight();

                // Drop shadow
                g2.setColor(new Color(2, 44, 76, 20));
                g2.fillRoundRect(2, 4, w - 4, h - 4, 18, 18);

                // Background
                GradientPaint bg = new GradientPaint(
                        0, 0, isSelected ? new Color(0xF0, 0xF9, 0xFF) : Color.WHITE,
                        0, h, isSelected ? new Color(0xE0, 0xF2, 0xFE) : new Color(0xF8, 0xFA, 0xFC)
                );
                g2.setPaint(bg);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);

                // Border
                if (isSelected) {
                    g2.setColor(type.equals(AVATAR_LADY) ? new Color(0xEC, 0x48, 0x99) : new Color(0x02, 0x84, 0xC7));
                    g2.setStroke(new BasicStroke(2.8f));
                } else {
                    g2.setColor(new Color(0xBA, 0xE6, 0xFD));
                    g2.setStroke(new BasicStroke(1.4f));
                }
                g2.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);
                g2.dispose();
            }
        };

        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(180, 190));
        card.setMaximumSize(new Dimension(190, 200));
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(12, 10, 10, 10));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel dpPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                int x = (getWidth() - dpSize) / 2;
                int y = (getHeight() - dpSize) / 2;
                drawAvatar(g2, x, y, dpSize, type);
                g2.dispose();
            }
        };
        dpPanel.setPreferredSize(new Dimension(dpSize + 6, dpSize + 6));
        dpPanel.setMaximumSize(new Dimension(dpSize + 6, dpSize + 6));
        dpPanel.setOpaque(false);
        dpPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(dpPanel);

        card.add(Box.createVerticalStrut(8));

        JLabel titleLbl = new JLabel(label);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        titleLbl.setForeground(TEXT);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);

        card.add(Box.createVerticalStrut(4));

        boolean isSel = type.equals(currentAvatarType);
        JLabel badge = new JLabel(isSel ? "✓ SELECTED" : "SELECT DP");
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setForeground(isSel ? CANDY_GREEN : MUTED);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(badge);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                saveAvatarType(type);
                BubbleOverlay.spawnBubbles(card, 14);
                if (dialog != null) {
                    dialog.getContentPane().repaint();
                }
            }
        });

        return card;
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
        if (client != null && client.isConnected()) {
            String tlsSuffix = client.isEncrypted() ? " • 🔒 TLS" : "";
            settingsServerLabel.setText("🔌 Server: Connected (" + lastHost + ":" + lastPort + ")" + tlsSuffix);
            connectStatusBadge.setText("● Connected (" + lastHost + ":" + lastPort + ")" + tlsSuffix);
            connectStatusBadge.setForeground(CANDY_GREEN);
        } else {
            settingsServerLabel.setText("🔌 Server: Disconnected");
            connectStatusBadge.setText("● Disconnected");
            connectStatusBadge.setForeground(MUTED);
        }
    }

    private void updateLobbyHeader() {
        String effectiveId = (myUsername != null && !myUsername.isEmpty()) ? "@" + myUsername : (currentGuestId != null ? currentGuestId : "Guest");
        lobbyUserProfileLabel.setText("👤 " + effectiveId);
        createPlayerIdLabel.setText("👤 Your Player ID: " + effectiveId);
        joinPlayerIdLabel.setText("👤 Your Player ID: " + effectiveId);
        roomPlayerIdLabel.setText("👤 You: " + effectiveId);

        boolean connected = (client != null && client.isConnected());
        String tlsSuffix = (connected && client.isEncrypted()) ? " • 🔒 TLS" : "";
        lobbyConnectionLabel.setText(connected ? "● Connected (" + lastHost + ":" + lastPort + ")" + tlsSuffix : "● Disconnected");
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
        cardLayout.show(cards, MAIN_MENU);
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

        JLabel footer = new JLabel("Default local server: localhost : 6000");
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
        card.setPreferredSize(new Dimension(430, 480));
        card.setMaximumSize(new Dimension(450, 500));
        card.setBorder(BorderFactory.createEmptyBorder(24, 36, 22, 36));

        // 1. Title & Subtitle
        JLabel title = new JLabel("PLAYER LOGIN");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("Sign in with your Player ID to play online");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(12));

        // 2. Error / Status Label
        loginErrorLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        loginErrorLabel.setForeground(CANDY_RED);
        loginErrorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(loginErrorLabel);

        card.add(Box.createVerticalStrut(8));

        // Pre-fill last used verified username if field is empty
        String savedUsername = loadLastUsername();
        if (!savedUsername.isEmpty() && loginUserField.getText().trim().isEmpty()) {
            loginUserField.setText(savedUsername);
        }

        // 3. Username field with caption
        card.add(createFieldLabelRow("Username (3-20: A-Z, 0-9, _)", 340));
        ThemedInputField userInput = new ThemedInputField("👤", loginUserField);
        userInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(userInput);

        card.add(Box.createVerticalStrut(10));

        // 4. Password field with caption
        card.add(createFieldLabelRow("Password (min 4 characters)", 340));
        ThemedInputField passInput = new ThemedInputField("🔒", loginPassField);
        passInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(passInput);

        card.add(Box.createVerticalStrut(6));

        // 5. Show password checkbox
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

        // 6. LOG IN BUTTON
        JButton loginButton = createGameButton("👤   LOG IN", CANDY_PURPLE, PURPLE_HOVER, 330, 44);
        loginButton.setFont(BUTTON_FONT);
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.addActionListener(e -> onLoginClicked());
        loginPassField.addActionListener(e -> onLoginClicked());
        loginUserField.addActionListener(e -> onLoginClicked());
        loginPanelSubmitBtn = loginButton;
        card.add(loginButton);

        card.add(Box.createVerticalStrut(10));

        // 7. RECOVER ACCOUNT / PASSWORD BUTTON
        JButton forgotBtn = createGameButton("🛟   FORGOT PASSWORD / RECOVER ID", CANDY_YELLOW, YELLOW_HOVER, 330, 38);
        forgotBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        forgotBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        forgotBtn.addActionListener(e -> showRecoveryDialog(loginUserField.getText().trim(), loginUserField));
        card.add(forgotBtn);

        card.add(Box.createVerticalStrut(10));

        // 8. CREATE ACCOUNT BUTTON
        JButton registerButton = createGameButton("📝   CREATE NEW ACCOUNT", CANDY_PINK, PINK_HOVER, 330, 42);
        registerButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.addActionListener(e -> {
            regUserField.setText(loginUserField.getText().trim());
            regPassField.setText(new String(loginPassField.getPassword()));
            regConfirmPassField.setText("");
            regErrorLabel.setForeground(CANDY_RED);
            regErrorLabel.setText(" ");
            cardLayout.show(cards, REGISTER);
        });
        card.add(registerButton);

        card.add(Box.createVerticalStrut(10));

        // 8. MAIN MENU BUTTON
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
        card.setPreferredSize(new Dimension(450, 725));
        card.setMaximumSize(new Dimension(470, 750));
        card.setBorder(BorderFactory.createEmptyBorder(16, 36, 16, 36));

        // 1. Title & Subtitle
        JLabel title = new JLabel("CREATE ACCOUNT");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("Choose a Player ID, password & Avatar DP");
        sub.setFont(BODY_FONT);
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(10));

        // 2. Error / Status Label
        regErrorLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        regErrorLabel.setForeground(CANDY_RED);
        regErrorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(regErrorLabel);

        card.add(Box.createVerticalStrut(6));

        // 3. Username input with caption
        card.add(createFieldLabelRow("Username (3-20: A-Z, 0-9, _)", 340));
        ThemedInputField userInput = new ThemedInputField("👤", regUserField);
        userInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(userInput);

        card.add(Box.createVerticalStrut(8));

        // 4. Password input with caption
        card.add(createFieldLabelRow("Password (min 4 chars, no '|')", 340));
        ThemedInputField passInput = new ThemedInputField("🔒", regPassField);
        passInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(passInput);

        card.add(Box.createVerticalStrut(8));

        // 5. Confirm Password input with caption
        card.add(createFieldLabelRow("Confirm Password", 340));
        ThemedInputField confirmInput = new ThemedInputField("🔒", regConfirmPassField);
        confirmInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(confirmInput);

        card.add(Box.createVerticalStrut(4));

        // 6. Show password checkbox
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

        card.add(Box.createVerticalStrut(4));

        // 6B. Security Question & Answer
        card.add(createFieldLabelRow("Security Question (for Recovery)", 340));
        regQuestionBox.setMaximumSize(new Dimension(340, 32));
        regQuestionBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(regQuestionBox);

        ThemedInputField regCustomQInput = new ThemedInputField("❓", regCustomQuestionField);
        regCustomQInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        regCustomQInput.setVisible(false);
        regQuestionBox.addActionListener(e -> {
            regCustomQInput.setVisible("Custom question...".equals(regQuestionBox.getSelectedItem()));
            card.revalidate();
            card.repaint();
        });
        card.add(Box.createVerticalStrut(4));
        card.add(regCustomQInput);

        card.add(createFieldLabelRow("Security Answer (case-insensitive)", 340));
        ThemedInputField regAnsInput = new ThemedInputField("🔑", regAnswerField);
        regAnsInput.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(regAnsInput);

        card.add(Box.createVerticalStrut(4));

        // 7. Inline Boy/Lady Avatar DP selector
        card.add(createInlineAvatarSelectorRow(340));

        card.add(Box.createVerticalStrut(12));

        // 8. REGISTER BUTTON
        JButton registerButton = createGameButton("📝   REGISTER ACCOUNT", CANDY_GREEN, GREEN_HOVER, 330, 44);
        registerButton.setFont(BUTTON_FONT);
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.addActionListener(e -> onRegisterClicked());
        regUserField.addActionListener(e -> onRegisterClicked());
        regPassField.addActionListener(e -> onRegisterClicked());
        regConfirmPassField.addActionListener(e -> onRegisterClicked());
        regPanelSubmitBtn = registerButton;
        card.add(registerButton);

        card.add(Box.createVerticalStrut(10));

        // 9. BACK TO LOGIN BUTTON
        JButton backBtn = createGameButton("←   BACK TO LOGIN", CANDY_PURPLE, PURPLE_HOVER, 330, 40);
        backBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> cardLayout.show(cards, LOGIN));
        card.add(backBtn);

        card.add(Box.createVerticalStrut(10));

        // 10. MAIN MENU BUTTON
        JButton menuBtn = createGameButton("🏠   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 330, 38);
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
    // 9. MULTIPLAYER HUB (3 PRIMARY BUTTONS: CREATE ROOM, JOIN ROOM, MAIN MENU)
    // ------------------------------------------------------------------

    private JPanel buildLobbyPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel();
        root.setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 0, 18));
        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(460, 535));
        card.setMaximumSize(new Dimension(480, 555));
        card.setBorder(BorderFactory.createEmptyBorder(22, 36, 22, 36));

        // 1. Star Logo
        StarLogoPanel logo = new StarLogoPanel(50);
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

        JLabel sub = new JLabel("PLAY WITH FRIENDS");
        sub.setFont(new Font("SansSerif", Font.BOLD, 13));
        sub.setForeground(CANDY_PINK);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(12));

        // 3. Connection Badge
        JPanel idBadge = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        idBadge.setBackground(new Color(245, 240, 255));
        idBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 205, 245), 1, true),
                BorderFactory.createEmptyBorder(4, 16, 4, 16)
        ));
        idBadge.setMaximumSize(new Dimension(380, 36));
        idBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        lobbyConnectionLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        lobbyConnectionLabel.setForeground(CANDY_GREEN);
        idBadge.add(lobbyConnectionLabel);
        card.add(idBadge);

        card.add(Box.createVerticalStrut(12));

        // ⚡ QUICK MATCH BUTTON
        JButton quickMatchBtn = createGameButton("⚡   QUICK MATCH", CANDY_GREEN, GREEN_HOVER, 340, 44);
        quickMatchBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        quickMatchBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        quickMatchBtn.setToolTipText("Join an open room or start a 2-player match instantly");
        quickMatchBtn.addActionListener(e -> {
            if (client != null && client.isConnected()) {
                client.send("QUICK_MATCH", String.valueOf(selectedTurnSeconds));
            }
        });
        card.add(quickMatchBtn);

        card.add(Box.createVerticalStrut(10));

        // 5. BUTTON 1: CREATE ROOM
        JButton createBtn = createGameButton("🏠   CREATE ROOM", CANDY_PURPLE, PURPLE_HOVER, 340, 44);
        createBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        createBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        createBtn.setToolTipText("Host a new game and get a Room Code to invite friends");
        createBtn.addActionListener(e -> cardLayout.show(cards, CREATE_ROOM));
        card.add(createBtn);

        card.add(Box.createVerticalStrut(12));

        // 6. BUTTON 2: JOIN ROOM
        JButton joinBtn = createGameButton("🔑   JOIN ROOM", CANDY_ORANGE, ORANGE_HOVER, 340, 46);
        joinBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        joinBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        joinBtn.setToolTipText("Enter a Room Code or browse open matches to join");
        joinBtn.addActionListener(e -> {
            refreshRoomsAndLobby();
            cardLayout.show(cards, JOIN_ROOM);
        });
        card.add(joinBtn);

        card.add(Box.createVerticalStrut(12));

        // 7. BUTTON 3: LEADERBOARD
        JButton leaderboardBtn = createGameButton("🏆   LEADERBOARD", CANDY_YELLOW, YELLOW_HOVER, 340, 44);
        leaderboardBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        leaderboardBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        leaderboardBtn.setToolTipText("View Top Ranked Players & Match Stats");
        leaderboardBtn.addActionListener(e -> showLeaderboardDialog());
        card.add(leaderboardBtn);

        card.add(Box.createVerticalStrut(12));

        // 8. BUTTON 4: MAIN MENU
        JButton menuBtn = createGameButton("←   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 340, 44);
        menuBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> {
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });
        card.add(menuBtn);

        card.add(Box.createVerticalStrut(18));

        // 8. Helpful Tip
        JLabel tipLbl = new JLabel("Fast & easy multiplayer • Invite friends with your Room Code");
        tipLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        tipLbl.setForeground(MUTED);
        tipLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(tipLbl);

        centerWrapper.add(card);
        root.add(centerWrapper, BorderLayout.CENTER);

        // Settings gear in bottom-right corner
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        bottomBar.setOpaque(false);
        bottomBar.add(createSettingsGearButton());
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    // ------------------------------------------------------------------
    // 9A. CREATE ROOM SCREEN
    // ------------------------------------------------------------------

    private JPanel buildCreateRoomPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 0, 18));
        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(480, 465));
        card.setMaximumSize(new Dimension(500, 485));
        card.setBorder(BorderFactory.createEmptyBorder(22, 28, 20, 28));

        // Header Title & Subtitle (No logo, No marbles, No infoBox per user request)
        JLabel title = new JLabel("🏠   CREATE A ROOM");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(CANDY_PURPLE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(2));

        JLabel sub = new JLabel("Host a match & invite friends with your Room Code");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(18));

        // Room Name Field
        JPanel namePanel = new JPanel();
        namePanel.setLayout(new BoxLayout(namePanel, BoxLayout.Y_AXIS));
        namePanel.setOpaque(false);
        namePanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        namePanel.setMaximumSize(new Dimension(420, 58));

        JLabel nameLbl = new JLabel("Room Name / Title:");
        nameLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        nameLbl.setForeground(TEXT);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        namePanel.add(nameLbl);
        namePanel.add(Box.createVerticalStrut(4));

        ThemedInputField nameInput = new ThemedInputField("🏠", createRoomNameField);
        nameInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        createRoomNameField.addActionListener(e -> onCreateRoomClicked());
        namePanel.add(nameInput);
        card.add(namePanel);

        card.add(Box.createVerticalStrut(14));

        // Player Count Selection (2 - 6 Players)
        JPanel countPanel = new JPanel();
        countPanel.setLayout(new BoxLayout(countPanel, BoxLayout.Y_AXIS));
        countPanel.setOpaque(false);
        countPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        countPanel.setMaximumSize(new Dimension(420, 58));

        JLabel countLbl = new JLabel("Number of Players (2 to 6):");
        countLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        countLbl.setForeground(TEXT);
        countLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        countPanel.add(countLbl);
        countPanel.add(Box.createVerticalStrut(6));

        JPanel countBtnRow = new JPanel(new GridLayout(1, 5, 8, 0));
        countBtnRow.setOpaque(false);
        countBtnRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        countBtnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton[] countBtns = new JButton[5];
        int[] counts = {2, 3, 4, 5, 6};
        int currentSelected = maxPlayersBox.getSelectedItem() instanceof Integer ? (Integer) maxPlayersBox.getSelectedItem() : 6;

        for (int i = 0; i < counts.length; i++) {
            final int c = counts[i];
            JButton b = new JButton(String.valueOf(c)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean sel = (maxPlayersBox.getSelectedItem() instanceof Integer && (Integer) maxPlayersBox.getSelectedItem() == c);
                    int w = getWidth();
                    int h = getHeight();
                    int arc = h;

                    g2.setColor(new Color(15, 23, 42, sel ? 30 : 15));
                    g2.fillRoundRect(2, 3, w - 4, h - 3, arc, arc);

                    int btnH = h - 2;
                    g2.setColor(sel ? CANDY_PURPLE : Color.WHITE);
                    g2.fillRoundRect(0, 0, w, btnH, arc, arc);

                    if (sel) {
                        g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 100), 0, btnH / 2, new Color(255, 255, 255, 10)));
                        g2.fillRoundRect(2, 1, w - 4, btnH / 2, arc, arc);

                        g2.setColor(new Color(255, 255, 255, 120));
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.drawRoundRect(1, 1, w - 2, btnH - 2, arc, arc);
                    } else {
                        g2.setColor(new Color(0x7D, 0xD3, 0xFC, 160));
                        g2.setStroke(new BasicStroke(1.3f));
                        g2.drawRoundRect(1, 1, w - 2, btnH - 2, arc, arc);
                    }

                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            b.setFont(new Font("SansSerif", Font.BOLD, 14));
            b.setFocusPainted(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setOpaque(false);
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
            countBtns[i] = b;
            updatePlayerCountButtonStyle(b, c == currentSelected);

            b.addActionListener(e -> {
                maxPlayersBox.setSelectedItem(c);
                for (int j = 0; j < counts.length; j++) {
                    updatePlayerCountButtonStyle(countBtns[j], counts[j] == c);
                    countBtns[j].repaint();
                }
            });
            countBtnRow.add(b);
        }
        countPanel.add(countBtnRow);
        card.add(countPanel);

        card.add(Box.createVerticalStrut(10));

        // Turn Timer Selection (15s / 30s / 60s)
        JPanel timerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        timerPanel.setOpaque(false);
        timerPanel.setMaximumSize(new Dimension(420, 40));
        JLabel timerLbl = new JLabel("Turn Timer:");
        timerLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        timerLbl.setForeground(TEXT);
        timerPanel.add(timerLbl);
        int[] roomTimers = {15, 30, 60};
        SelectableGameButton[] rtBtns = new SelectableGameButton[3];
        for (int i = 0; i < roomTimers.length; i++) {
            final int sec = roomTimers[i];
            final int tIdx = i;
            rtBtns[i] = new SelectableGameButton(sec + "s", sec == selectedTurnSeconds, CANDY_CYAN, CYAN_HOVER, 66, 30);
            rtBtns[i].setFont(new Font("SansSerif", Font.BOLD, 11));
            rtBtns[i].addActionListener(e -> {
                selectedTurnSeconds = sec;
                for (int j = 0; j < rtBtns.length; j++) {
                    rtBtns[j].setSelectedState(j == tIdx);
                }
            });
            timerPanel.add(rtBtns[i]);
        }
        card.add(timerPanel);

        card.add(Box.createVerticalStrut(12));

        // Create Button
        JButton createBtn = createGameButton("🏠   CREATE ROOM", CANDY_PURPLE, PURPLE_HOVER, 420, 48);
        createBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        createBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        createBtn.addActionListener(e -> onCreateRoomClicked());
        card.add(createBtn);

        card.add(Box.createVerticalStrut(10));

        // Back to Lobby Button
        JButton backBtn = createGameButton("←   BACK TO LOBBY", SECONDARY_BTN, SECONDARY_BTN_HOVER, 420, 40);
        backBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> cardLayout.show(cards, LOBBY));
        card.add(backBtn);

        card.add(Box.createVerticalStrut(8));

        // Main Menu Button
        JButton menuBtn = createGameButton("🏠   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 420, 36);
        menuBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> {
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });
        card.add(menuBtn);

        centerWrapper.add(card);
        root.add(centerWrapper, BorderLayout.CENTER);

        // Settings gear in bottom-right corner
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        bottomBar.setOpaque(false);
        bottomBar.add(createSettingsGearButton());
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    // ------------------------------------------------------------------
    // 9B. JOIN ROOM SCREEN
    // ------------------------------------------------------------------

    private JPanel buildJoinRoomPanel() {
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 0, 18));
        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);

        ChineseCheckersCardPanel card = new ChineseCheckersCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(480, 480));
        card.setMaximumSize(new Dimension(500, 500));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Header Title & Subtitle (No logo, No marbles, No idBadge per user request)
        JLabel title = new JLabel("🔑   JOIN A ROOM");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(CANDY_ORANGE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(2));

        JLabel sub = new JLabel("Enter a Room Code or browse open matches below");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(MUTED);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);

        card.add(Box.createVerticalStrut(14));

        // Join with Code Subcard
        JPanel codeSubCard = new JPanel();
        codeSubCard.setLayout(new BoxLayout(codeSubCard, BoxLayout.Y_AXIS));
        codeSubCard.setOpaque(false);
        codeSubCard.setMaximumSize(new Dimension(430, 66));
        codeSubCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel codeLbl = new JLabel("Enter Room Code / ID:");
        codeLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        codeLbl.setForeground(TEXT);
        codeLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        codeSubCard.add(codeLbl);
        codeSubCard.add(Box.createVerticalStrut(4));

        JPanel codeRow = new JPanel(new BorderLayout(8, 0));
        codeRow.setOpaque(false);
        codeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        codeRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        ThemedInputField codeInput = new ThemedInputField("🔑", joinRoomField);
        joinRoomField.setFont(new Font("SansSerif", Font.BOLD, 14));
        joinRoomField.setToolTipText("Enter Room Code");
        joinRoomField.addActionListener(e -> onJoinRoomClicked());
        codeRow.add(codeInput, BorderLayout.CENTER);

        JButton joinCodeBtn = createGameButton("JOIN", CANDY_ORANGE, ORANGE_HOVER, 100, 42);
        joinCodeBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        joinCodeBtn.addActionListener(e -> onJoinRoomClicked());
        codeRow.add(joinCodeBtn, BorderLayout.EAST);

        codeSubCard.add(codeRow);
        card.add(codeSubCard);

        card.add(Box.createVerticalStrut(10));

        // Divider
        JLabel orLbl = new JLabel("─── OR SELECT AN OPEN ROOM ───");
        orLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        orLbl.setForeground(MUTED);
        orLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(orLbl);

        card.add(Box.createVerticalStrut(8));

        // Column Headers for Open Rooms (Clean structured table header)
        JPanel roomColHeaders = new JPanel(new BorderLayout(8, 0));
        roomColHeaders.setOpaque(false);
        roomColHeaders.setMaximumSize(new Dimension(430, 20));
        roomColHeaders.setBorder(BorderFactory.createEmptyBorder(0, 8, 2, 8));

        JLabel colName = new JLabel("ROOM NAME & HOST");
        colName.setFont(new Font("SansSerif", Font.BOLD, 11));
        colName.setForeground(MUTED);
        roomColHeaders.add(colName, BorderLayout.WEST);

        JPanel colRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        colRight.setOpaque(false);
        JLabel colPlayers = new JLabel("PLAYERS");
        colPlayers.setFont(new Font("SansSerif", Font.BOLD, 11));
        colPlayers.setForeground(MUTED);
        colRight.add(colPlayers);

        JLabel colStatus = new JLabel("STATUS");
        colStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        colStatus.setForeground(MUTED);
        colRight.add(colStatus);

        roomColHeaders.add(colRight, BorderLayout.EAST);
        card.add(roomColHeaders);

        card.add(Box.createVerticalStrut(4));

        // Open Rooms List
        availableRoomsList.setCellRenderer(new RoomCardRenderer());
        availableRoomsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        availableRoomsList.setBackground(PANEL);

        JScrollPane scroll = new JScrollPane(availableRoomsList);
        scroll.setBorder(BorderFactory.createLineBorder(PANEL_BORDER));
        scroll.getViewport().setBackground(PANEL);
        scroll.setPreferredSize(new Dimension(430, 115));
        scroll.setMaximumSize(new Dimension(440, 120));
        scroll.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(scroll);

        card.add(Box.createVerticalStrut(8));

        // Open Rooms Action Buttons
        JPanel roomButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        roomButtons.setOpaque(false);
        roomButtons.setMaximumSize(new Dimension(430, 36));
        roomButtons.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton joinSelectedBtn = createGameButton("⚔  JOIN SELECTED", CANDY_GREEN, GREEN_HOVER, 210, 36);
        joinSelectedBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        joinSelectedBtn.addActionListener(e -> onJoinSelectedRoomClicked());

        JButton refreshBtn = new JButton("🔄  REFRESH");
        styleButton(refreshBtn, SECONDARY_BTN);
        refreshBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        refreshBtn.addActionListener(e -> refreshRoomsAndLobby());

        roomButtons.add(joinSelectedBtn);
        roomButtons.add(refreshBtn);
        card.add(roomButtons);

        card.add(Box.createVerticalStrut(12));

        // Back to Lobby Button
        JButton backBtn = createGameButton("←   BACK TO LOBBY", SECONDARY_BTN, SECONDARY_BTN_HOVER, 430, 40);
        backBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> cardLayout.show(cards, LOBBY));
        card.add(backBtn);

        card.add(Box.createVerticalStrut(8));

        // Main Menu Button
        JButton menuBtn = createGameButton("🏠   MAIN MENU", CANDY_CYAN, CYAN_HOVER, 430, 36);
        menuBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> {
            cleanupActiveGame();
            cardLayout.show(cards, MAIN_MENU);
        });
        card.add(menuBtn);

        centerWrapper.add(card);
        root.add(centerWrapper, BorderLayout.CENTER);

        // Settings gear in bottom-right corner
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        bottomBar.setOpaque(false);
        bottomBar.add(createSettingsGearButton());
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    private void updatePlayerCountButtonStyle(JButton b, boolean isSelected) {
        b.setForeground(isSelected ? Color.WHITE : TEXT);
        b.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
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
        CandyWorldBackgroundPanel root = new CandyWorldBackgroundPanel(new BorderLayout(14, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 20, 14, 20));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.add(createAvatarHeaderButton(), BorderLayout.WEST);
        root.add(topBar, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        contentPanel.setPreferredSize(new Dimension(660, 520));
        contentPanel.setMaximumSize(new Dimension(680, 540));

        // Top Room Info Header Card (Medium sized card)
        ChineseCheckersCardPanel header = new ChineseCheckersCardPanel();
        header.setLayout(new BorderLayout(14, 4));
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JPanel leftHeader = new JPanel();
        leftHeader.setLayout(new BoxLayout(leftHeader, BoxLayout.Y_AXIS));
        leftHeader.setOpaque(false);

        roomNameHeadingLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        roomNameHeadingLabel.setForeground(CANDY_PURPLE);
        leftHeader.add(roomNameHeadingLabel);

        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        idRow.setOpaque(false);
        roomIdLabel.setFont(SECTION_FONT);
        roomIdLabel.setForeground(TEXT);
        idRow.add(roomIdLabel);

        JButton copyIdBtn = new JButton("📋 Copy Code");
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

        contentPanel.add(header);
        contentPanel.add(Box.createVerticalStrut(12));

        // Center Players Slots Container
        ChineseCheckersCardPanel center = new ChineseCheckersCardPanel();
        center.setLayout(new BorderLayout(8, 10));
        center.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel titleSubPanel = new JPanel();
        titleSubPanel.setLayout(new BoxLayout(titleSubPanel, BoxLayout.Y_AXIS));
        titleSubPanel.setOpaque(false);

        JLabel playersTitle = new JLabel("👥   PLAYERS IN WAITING ROOM");
        playersTitle.setFont(SECTION_FONT);
        playersTitle.setForeground(CANDY_PURPLE);
        titleSubPanel.add(playersTitle);

        JLabel playersSub = new JLabel("Players who join with your Room Code will appear below.");
        playersSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        playersSub.setForeground(MUTED);
        titleSubPanel.add(playersSub);

        center.add(titleSubPanel, BorderLayout.NORTH);

        roomPlayerSlotsContainer.setOpaque(false);
        roomPlayerSlotsContainer.setLayout(new GridLayout(0, 1, 6, 6));

        JScrollPane scroll = new JScrollPane(roomPlayerSlotsContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        center.add(scroll, BorderLayout.CENTER);

        contentPanel.add(center);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.add(contentPanel);
        root.add(centerWrapper, BorderLayout.CENTER);

        // Bottom Actions Bar
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftActions.setOpaque(false);
        leftActions.add(createSettingsGearButton());

        roomWaitingStatusMsg.setFont(new Font("SansSerif", Font.BOLD, 13));
        roomWaitingStatusMsg.setForeground(CANDY_ORANGE);
        roomWaitingStatusMsg.setPreferredSize(new Dimension(380, 28));
        leftActions.add(roomWaitingStatusMsg);

        bottomBar.add(leftActions, BorderLayout.WEST);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        // PLAY / START GAME -> Green #45C85A
        startRoomButton.setPreferredSize(new Dimension(190, 42));
        startRoomButton.setText("▶   PLAY GAME");
        startRoomButton.addActionListener(e -> client.send("START_ROOM", currentRoomId));
        rightActions.add(startRoomButton);

        // LEAVE ROOM -> Red #F44336
        JButton leaveButton = createGameButton("←   BACK (LEAVE ROOM)", CANDY_RED, RED_HOVER, 190, 42);
        leaveButton.addActionListener(e -> client.send("LEAVE_ROOM", currentRoomId));
        rightActions.add(leaveButton);

        bottomBar.add(rightActions, BorderLayout.EAST);
        root.add(bottomBar, BorderLayout.SOUTH);

        return root;
    }

    private void updateRoomWaitingLobby() {
        roomNameHeadingLabel.setText("⚔ " + (currentRoomName != null && !currentRoomName.isEmpty() ? currentRoomName : "Room"));
        roomIdLabel.setText("Room Code: " + (currentRoomId != null ? currentRoomId : ""));
        int curCount = currentRoomPlayers.size();
        roomCapacityLabel.setText("Players: " + curCount + " / 6");

        roomPlayerSlotsContainer.removeAll();

        // Joined players only (slots appear dynamically as players enter per user request)
        for (int i = 0; i < curCount; i++) {
            String pName = currentRoomPlayers.get(i);
            boolean isPlayerHost = (i == 0);
            boolean isMe = (pName != null && pName.equals(myUsername));
            String playerAvatar = isMe ? currentAvatarType : ((i % 2 == 1) ? AVATAR_LADY : AVATAR_BOY);

            JPanel slot = new JPanel(new BorderLayout(10, 0));
            slot.setBackground(Color.WHITE);
            slot.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(isPlayerHost ? CANDY_PURPLE : PANEL_BORDER, 1),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            left.setOpaque(false);
            left.add(new UserAvatarIcon(pName, 32, playerAvatar));
            JLabel nameLbl = new JLabel(pName + (isMe ? " (You)" : ""));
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

        startRoomButton.setVisible(isHost);
        startRoomButton.setEnabled(isHost && curCount >= 2);
        if (isHost) {
            startRoomButton.setText(curCount >= 2 ? "▶   PLAY (" + curCount + " PLAYERS)" : "▶   PLAY GAME");
            if (curCount < 2) {
                roomWaitingStatusMsg.setText("Waiting for friends to join with code " + (currentRoomId != null ? currentRoomId : "") + "...");
            } else {
                roomWaitingStatusMsg.setText("● Players ready! Click Play Game to start.");
            }
            roomWaitingStatusMsg.setVisible(true);
        } else {
            roomWaitingStatusMsg.setText("● Joined room! Waiting for host to click Play Game...");
            roomWaitingStatusMsg.setVisible(true);
        }

        roomPlayerSlotsContainer.revalidate();
        roomPlayerSlotsContainer.repaint();
    }

    private void copyRoomIdToClipboard() {
        if (currentRoomId != null) {
            java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(currentRoomId);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
            JOptionPane.showMessageDialog(this, "Room Code copied to clipboard: " + currentRoomId + "\nShare this code with your friends so they can join!", "Code Copied", JOptionPane.INFORMATION_MESSAGE);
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

        // 1. NORTH: Top Header Bar styled with Natural Water card panel
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(2, 12, 4, 12));

        ChineseCheckersCardPanel topPill = new ChineseCheckersCardPanel();
        topPill.setLayout(new BorderLayout());
        topPill.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));

        JPanel topLeftInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topLeftInfo.setOpaque(false);
        topLeftInfo.add(new UserAvatarIcon(myUsername, 26));
        hudBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        hudBadgeLabel.setForeground(CANDY_PURPLE);
        topLeftInfo.add(hudBadgeLabel);
        topPill.add(topLeftInfo, BorderLayout.WEST);

        gameTimeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        gameTimeLabel.setForeground(TEXT);
        topPill.add(gameTimeLabel, BorderLayout.EAST);

        topBar.add(topPill, BorderLayout.CENTER);
        root.add(topBar, BorderLayout.NORTH);

        // 2. WEST: Player List column (~225px)
        ChineseCheckersCardPanel westPanel = new ChineseCheckersCardPanel();
        westPanel.setLayout(new BorderLayout(0, 8));
        westPanel.setPreferredSize(new Dimension(225, 540));
        westPanel.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));

        JPanel westHeader = new JPanel();
        westHeader.setOpaque(false);
        westHeader.setLayout(new BoxLayout(westHeader, BoxLayout.Y_AXIS));

        JLabel playersTitle = new JLabel("👥 PLAYERS");
        playersTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        playersTitle.setForeground(CANDY_PURPLE);
        playersTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel playersSubtitle = new JLabel("In-Game Contestants & Goal Progress");
        playersSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 10));
        playersSubtitle.setForeground(MUTED);
        playersSubtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        westHeader.add(playersTitle);
        westHeader.add(Box.createVerticalStrut(2));
        westHeader.add(playersSubtitle);
        westPanel.add(westHeader, BorderLayout.NORTH);

        playerListContainer.setOpaque(false);
        playerListContainer.setLayout(new BoxLayout(playerListContainer, BoxLayout.Y_AXIS));

        JScrollPane playerScroll = new JScrollPane(playerListContainer);
        playerScroll.setOpaque(false);
        playerScroll.getViewport().setOpaque(false);
        playerScroll.setBorder(null);
        playerScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        playerScroll.getVerticalScrollBar().setUnitIncrement(12);

        westPanel.add(playerScroll, BorderLayout.CENTER);
        root.add(westPanel, BorderLayout.WEST);

        // 3. CENTER: BoardPanel (Seamless over Natural Water background)
        boardPanel.setOpaque(false);
        boardPanel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        boardPanel.setSoundListener(new BoardPanel.BoardSoundListener() {
            @Override
            public void onMarbleSelected() {
                SoundEngine.playSelect();
            }

            @Override
            public void onInvalidClick() {
                SoundEngine.playInvalid();
            }
        });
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

        // 4. EAST: Turn Info + Match Stats + Quick Reactions (~225px)
        JPanel eastPanel = new JPanel();
        eastPanel.setOpaque(false);
        eastPanel.setLayout(new BoxLayout(eastPanel, BoxLayout.Y_AXIS));
        eastPanel.setPreferredSize(new Dimension(225, 540));
        eastPanel.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

        // Active Turn Card
        ChineseCheckersCardPanel turnCard = new ChineseCheckersCardPanel();
        turnCard.setLayout(new BoxLayout(turnCard, BoxLayout.Y_AXIS));
        turnCard.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        turnCard.setMaximumSize(new Dimension(220, 172));
        turnCard.setPreferredSize(new Dimension(220, 168));
        turnCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel turnHeader = new JLabel("⏱  ACTIVE TURN");
        turnHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        turnHeader.setForeground(CANDY_PURPLE);
        turnHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnBadgeLabel.setOpaque(false);
        eastTurnBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        eastTurnBadgeLabel.setBackground(CANDY_GREEN);
        eastTurnBadgeLabel.setForeground(Color.WHITE);
        eastTurnBadgeLabel.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14));
        eastTurnBadgeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnPlayerLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        eastTurnPlayerLabel.setForeground(TEXT);
        eastTurnPlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        eastTurnTimerLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
        eastTurnTimerLabel.setForeground(CANDY_GREEN);
        eastTurnTimerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel timerNote = new JLabel("Auto-moves on 00s");
        timerNote.setFont(new Font("SansSerif", Font.PLAIN, 10));
        timerNote.setForeground(MUTED);
        timerNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnCard.add(turnHeader);
        turnCard.add(Box.createVerticalStrut(6));
        turnCard.add(eastTurnBadgeLabel);
        turnCard.add(Box.createVerticalStrut(5));
        turnCard.add(eastTurnPlayerLabel);
        turnCard.add(Box.createVerticalStrut(3));
        turnCard.add(eastTurnTimerLabel);
        turnCard.add(Box.createVerticalStrut(2));
        turnCard.add(timerNote);

        eastPanel.add(turnCard);
        eastPanel.add(Box.createVerticalStrut(8));

        // Match Stats Card
        ChineseCheckersCardPanel statsCard = new ChineseCheckersCardPanel();
        statsCard.setLayout(new BoxLayout(statsCard, BoxLayout.Y_AXIS));
        statsCard.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        statsCard.setMaximumSize(new Dimension(220, 134));
        statsCard.setPreferredSize(new Dimension(220, 130));
        statsCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel statsHeader = new JLabel("📊  MATCH STATS");
        statsHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        statsHeader.setForeground(CANDY_PURPLE);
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

        // Quick Reactions & Chat Card
        ChineseCheckersCardPanel chatCard = new ChineseCheckersCardPanel();
        chatCard.setLayout(new BoxLayout(chatCard, BoxLayout.Y_AXIS));
        chatCard.setBorder(BorderFactory.createEmptyBorder(11, 8, 12, 8));
        chatCard.setMaximumSize(new Dimension(220, 158));
        chatCard.setPreferredSize(new Dimension(220, 154));
        chatCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel chatHeader = new JLabel("💬  QUICK CHAT");
        chatHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        chatHeader.setForeground(CANDY_PURPLE);
        chatHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel emotesRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        emotesRow.setOpaque(false);
        emotesRow.setPreferredSize(new Dimension(200, 62));
        emotesRow.setMaximumSize(new Dimension(204, 66));
        String[] emotes = {"GG!", "Nice!", "Wow!", "GL!", "Hi!"};
        for (String em : emotes) {
            JButton emBtn = new JButton(em) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isPressed()) {
                        g2.setColor(new Color(0xBA, 0xE6, 0xFD));
                    } else if (getModel().isRollover()) {
                        g2.setColor(new Color(0xE0, 0xF2, 0xFE));
                    } else {
                        g2.setColor(Color.WHITE);
                    }
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                    g2.setColor(new Color(0x7D, 0xD3, 0xFC));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            emBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
            emBtn.setForeground(TEXT);
            emBtn.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            emBtn.setFocusPainted(false);
            emBtn.setContentAreaFilled(false);
            emBtn.setBorderPainted(false);
            emBtn.setOpaque(false);
            emBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            emBtn.addActionListener(e -> sendQuickEmote(em));
            emotesRow.add(emBtn);
        }

        JButton openChatBtn = createGameButton("💬 CHAT ROOM", CANDY_PINK, PINK_HOVER, 185, 34);
        openChatBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        openChatBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        openChatBtn.addActionListener(e -> showChatDialog());

        chatCard.add(chatHeader);
        chatCard.add(Box.createVerticalStrut(4));
        chatCard.add(emotesRow);
        chatCard.add(Box.createVerticalStrut(4));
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
                saveServerEndpoint(host, port);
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
            loginErrorLabel.setForeground(CANDY_RED);
            loginErrorLabel.setText("Please enter username and password.");
            return;
        }

        if (loginPanelSubmitBtn != null) {
            loginPanelSubmitBtn.setEnabled(false);
            loginPanelSubmitBtn.setText("CONNECTING...");
        }
        loginErrorLabel.setForeground(CANDY_CYAN);
        loginErrorLabel.setText("Logging in...");
        connectStatusBadge.setText("● Connecting & Logging in...");
        connectStatusBadge.setForeground(CANDY_ORANGE);

        connectSocketAsync(lastHost, lastPort, () -> {
            connectStatusBadge.setText("● Connected");
            connectStatusBadge.setForeground(CANDY_GREEN);
            client.send("LOGIN", user, pass);
        }, error -> {
            resetAuthButtons();
            connectStatusBadge.setText("● Connection Failed: " + error);
            connectStatusBadge.setForeground(CANDY_RED);
            loginErrorLabel.setForeground(CANDY_RED);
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
        String secQ = "Custom question...".equals(regQuestionBox.getSelectedItem())
                ? regCustomQuestionField.getText().trim()
                : String.valueOf(regQuestionBox.getSelectedItem()).trim();
        String secA = regAnswerField.getText().trim();

        regErrorLabel.setForeground(CANDY_RED);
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
        if (!server.authentication.AuthManager.isValidRecoveryQuestion(secQ)) {
            regErrorLabel.setText("Security question must be 4-120 chars (no '|').");
            return;
        }
        if (!server.authentication.AuthManager.isValidRecoveryAnswer(secA)) {
            regErrorLabel.setText("Security answer must be 2-100 chars (no '|').");
            return;
        }

        if (regPanelSubmitBtn != null) {
            regPanelSubmitBtn.setEnabled(false);
            regPanelSubmitBtn.setText("CONNECTING...");
        }
        regErrorLabel.setForeground(CANDY_CYAN);
        regErrorLabel.setText("Connecting & Registering...");
        connectSocketAsync(lastHost, lastPort, () -> {
            client.send("REGISTER", user, pass, secQ, secA);
        }, error -> {
            resetAuthButtons();
            regErrorLabel.setForeground(CANDY_RED);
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
        client.send("CREATE_ROOM", "CHINESE_CHECKERS", String.valueOf(maxP), roomName, String.valueOf(selectedTurnSeconds));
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
        currentGuestId = generateUniqueGuestId();
        updateHomeAccountHeader();
        updateLobbyHeader();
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
                resetAuthButtons();
                if (pendingGuestUsername != null) {
                    client.send("LOGIN", pendingGuestUsername, pendingGuestPassword);
                } else {
                    setStatus("Registered successfully! You can now log in.");
                    regErrorLabel.setText(" ");
                    String createdUser = regUserField.getText().trim();
                    regPassField.setText("");
                    regConfirmPassField.setText("");
                    loginUserField.setText(createdUser);
                    loginPassField.setText("");
                    loginErrorLabel.setForeground(CANDY_GREEN);
                    loginErrorLabel.setText("✓ Account created! You can now log in.");
                    if (activeIdStatusLabel != null) {
                        activeIdStatusLabel.setText("✓ Account created! You can now log in.");
                        activeIdStatusLabel.setForeground(CANDY_GREEN);
                    } else {
                        cardLayout.show(cards, LOGIN);
                    }
                }
                break;

            case "REGISTER_FAILED":
                resetAuthButtons();
                if (pendingGuestUsername != null && pendingGuestUsername.startsWith("Guest_")) {
                    pendingGuestUsername = null;
                    pendingGuestPassword = null;
                    autoLoginGuest();
                } else {
                    pendingGuestUsername = null;
                    pendingGuestPassword = null;
                    String regErr = arg(parts, 1);
                    setStatus("Registration failed: " + regErr);
                    regErrorLabel.setForeground(CANDY_RED);
                    regErrorLabel.setText(regErr.isEmpty() ? "Registration failed. Please try again." : regErr);
                    if (activeIdStatusLabel != null) {
                        activeIdStatusLabel.setText(regErr.isEmpty() ? "Registration failed. Try another ID." : regErr);
                        activeIdStatusLabel.setForeground(CANDY_RED);
                    }
                }
                break;

            case "LOGIN_SUCCESS":
                resetAuthButtons();
                sessionId = arg(parts, 1);
                myUsername = arg(parts, 2);
                saveLastUsername(myUsername);
                pendingGuestUsername = null;
                pendingGuestPassword = null;
                loginErrorLabel.setForeground(CANDY_RED);
                loginErrorLabel.setText(" ");
                updateLobbyHeader();
                updateSettingsStatus();
                updateHomeAccountHeader();
                setStatus("Connected as " + myUsername);
                if (createRoomNameField != null) {
                    createRoomNameField.setText(myUsername + "'s Room");
                }
                if (activeIdDialog != null && activeIdDialog.isShowing()) {
                    activeIdDialog.dispose();
                    activeIdDialog = null;
                }

                if (authReturnScreen.equals(MAIN_MENU)) {
                    // Stay on current screen
                } else if (authReturnScreen.equals(SETTINGS)) {
                    cardLayout.show(cards, SETTINGS);
                } else if (authReturnScreen.equals(CREATE_ROOM)) {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    cardLayout.show(cards, CREATE_ROOM);
                } else if (authReturnScreen.equals(JOIN_ROOM)) {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    cardLayout.show(cards, JOIN_ROOM);
                } else {
                    client.send("LIST_ROOMS");
                    client.send("LOBBY");
                    cardLayout.show(cards, LOBBY);
                }
                break;

            case "LOGIN_FAILED":
                resetAuthButtons();
                if (pendingGuestUsername != null && pendingGuestUsername.startsWith("Guest_")) {
                    pendingGuestUsername = null;
                    pendingGuestPassword = null;
                    autoLoginGuest();
                } else {
                    pendingGuestUsername = null;
                    pendingGuestPassword = null;
                    String loginErr = arg(parts, 1);
                    setStatus("Login failed: " + loginErr);
                    loginErrorLabel.setForeground(CANDY_RED);
                    loginErrorLabel.setText(loginErr.isEmpty() ? "Invalid username or password." : loginErr);
                    if (activeIdStatusLabel != null) {
                        activeIdStatusLabel.setText(loginErr.isEmpty() ? "Invalid username or password." : loginErr);
                        activeIdStatusLabel.setForeground(CANDY_RED);
                    }
                }
                break;

            case "LOGOUT_SUCCESS":
                resetSessionState();
                onlineMatchWins = 0;
                onlineMatchGames = 0;
                refreshStatsUiLabels();
                updateSettingsStatus();
                cleanupActiveGame();
                setStatus("Logged out.");
                cardLayout.show(cards, MAIN_MENU);
                break;

            case "RECOVERY_QUESTION":
            case "RECOVERY_QUESTION_FAILED":
            case "RECOVER_PASSWORD_SUCCESS":
            case "RECOVER_PASSWORD_FAILED":
            case "RECOVER_ACCOUNT_SUCCESS":
            case "RECOVER_ACCOUNT_FAILED":
            case "SET_RECOVERY_SUCCESS":
            case "SET_RECOVERY_FAILED":
                if (activeRecoveryHandler != null) {
                    activeRecoveryHandler.accept(parts);
                }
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
                if (arg(parts, 1).equals(currentRoomId) || currentRoomId == null) {
                    currentRoomId = arg(parts, 1);
                    if (parts.length > 2 && !arg(parts, 2).isBlank()) {
                        try {
                            activeTurnTimeLimitSeconds = Math.max(10, Math.min(120, Integer.parseInt(arg(parts, 2).trim())));
                        } catch (NumberFormatException ignored) {}
                    }
                    cleanupActiveGame();
                    isAiMode = false;
                    isGameActive = true;
                    gameStartTimeMillis = System.currentTimeMillis();
                    totalMovesInGame = 0;
                    updateEastTimerDisplay();

                    setStatus("Game started!");
                    hudBadgeLabel.setText("MULTIPLAYER ROOM  •  " + currentRoomId + "  •  " + activeTurnTimeLimitSeconds + "s");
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
                    SoundEngine.playMove();
                    String current = arg(parts, 2);
                    totalMovesInGame++;
                    updateMultiplayerTurnHud(current);
                    boardPanel.updateState(lastBoardState, current);
                    updatePlayerProgressCounts(lastBoardState);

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
                SoundEngine.playInvalid();
                setStatus("Move rejected: " + arg(parts, 1));
                break;

            case "PLAYER_STATS":
                if (parts.length >= 4) {
                    String statsUser = arg(parts, 1);
                    if (statsUser.equals(myUsername)) {
                        try {
                            onlineMatchWins = Math.max(0, Integer.parseInt(arg(parts, 2)));
                            onlineMatchGames = Math.max(onlineMatchWins, Integer.parseInt(arg(parts, 3)));
                            if (parts.length > 4 && !arg(parts, 4).isBlank()) {
                                onlineElo = Integer.parseInt(arg(parts, 4).trim());
                            }
                            if (parts.length > 5 && !arg(parts, 5).isBlank()) {
                                onlineXp = Integer.parseInt(arg(parts, 5).trim());
                            }
                            if (parts.length > 6 && !arg(parts, 6).isBlank()) {
                                onlineLevel = Integer.parseInt(arg(parts, 6).trim());
                            }
                            if (parts.length > 7 && !arg(parts, 7).isBlank()) {
                                onlineTier = arg(parts, 7).trim();
                            }
                            if (parts.length > 8 && !arg(parts, 8).isBlank()) {
                                onlineAchievementsCsv = arg(parts, 8).trim();
                            }
                            refreshStatsUiLabels();
                        } catch (NumberFormatException ignored) {}
                    }
                }
                break;

            case "LEADERBOARD":
                leaderboardRows.clear();
                String lbPayload = arg(parts, 1);
                if (!lbPayload.isEmpty()) {
                    for (String item : lbPayload.split(";")) {
                        String[] cols = item.split(",");
                        if (cols.length >= 3) {
                            String eloCol = cols.length > 3 ? cols[3] : "1000";
                            String tierCol = cols.length > 4 ? cols[4] : "Silver";
                            leaderboardRows.add(new String[] {cols[0], cols[1], cols[2], eloCol, tierCol});
                        }
                    }
                }
                refreshLeaderboardDialogUi();
                break;

            case "REACTION":
                if (parts.length >= 4 && arg(parts, 1).equals(currentRoomId)) {
                    String reactSender = arg(parts, 2);
                    String reactEmoji = arg(parts, 3);
                    SoundEngine.playReaction();
                    appendChatMessage(reactSender, "🎭 " + reactEmoji);
                    setStatus(reactSender + " reacted " + reactEmoji);
                }
                break;

            case "ROOM_INVITE":
                if (parts.length >= 4) {
                    String fromUser = arg(parts, 1);
                    String invRoomId = arg(parts, 2);
                    String invRoomName = arg(parts, 3);
                    SoundEngine.playInvite();
                    int choice = JOptionPane.showConfirmDialog(
                            this,
                            "@" + fromUser + " invited you to join \"" + invRoomName + "\" [" + invRoomId + "].\nJoin now?",
                            "Room Invitation",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    if (choice == JOptionPane.YES_OPTION && client != null && client.isConnected()) {
                        client.send("JOIN_ROOM", invRoomId);
                    }
                }
                break;

            case "END_TURN_FAILED":
                setStatus("Could not end turn: " + arg(parts, 1));
                break;

            case "CHAT":
                String chatRoomId = arg(parts, 1);
                String chatSender = arg(parts, 2);
                String chatMsg = (parts.length >= 4) ? arg(parts, 3) : "";
                if (parts.length > 4) {
                    StringBuilder sbChat = new StringBuilder(chatMsg);
                    for (int i = 4; i < parts.length; i++) {
                        sbChat.append("|").append(parts[i]);
                    }
                    chatMsg = sbChat.toString();
                }
                if (currentRoomId != null && currentRoomId.equals(chatRoomId)) {
                    appendChatMessage(chatSender, chatMsg);
                }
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
        ChineseCheckersCardPanel p = new ChineseCheckersCardPanel();
        p.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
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
