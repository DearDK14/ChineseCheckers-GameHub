package server.authentication;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AuthManager {

    // Sessions are invalidated after this long with no activity.
    private static final long SESSION_TTL_MILLIS = 2 * 60 * 60 * 1000L; // 2 hours

    // 3-20 chars, letters/digits/underscore only. Also guarantees
    // usernames can never contain "|", which would otherwise break
    // the wire protocol's pipe-delimited framing.
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[A-Za-z0-9_]{3,20}$");

    private static final int MIN_PASSWORD_LENGTH = 4;
    private static final int MAX_PASSWORD_LENGTH = 128;

    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int PBKDF2_KEY_BITS = 256;
    private static final String PBKDF2_PREFIX = "pbkdf2$";

    private static final int MAX_FAILED_LOGINS = 8;
    private static final long LOGIN_LOCKOUT_MILLIS = 15_000L;

    private static final SecureRandom RANDOM = new SecureRandom();

    private static class FailedLoginTracker {
        int attempts;
        long lockedUntil;
    }

    private static class StoredCredential {
        final String salt;
        final String hash;

        StoredCredential(String salt, String hash) {
            this.salt = salt;
            this.hash = hash;
        }
    }

    private static class Session {
        final String username;
        volatile long lastActive;

        Session(String username) {
            this.username = username;
            this.lastActive = System.currentTimeMillis();
        }
    }

    private final Path storageFile;
    private final Map<String, StoredCredential> users;
    private final Map<String, Session> sessions;
    private final Map<String, FailedLoginTracker> failedLogins;

    public AuthManager() {
        this(null);
    }

    public AuthManager(Path storageFile) {
        this.storageFile = storageFile;
        this.users = new ConcurrentHashMap<>();
        this.sessions = new ConcurrentHashMap<>();
        this.failedLogins = new ConcurrentHashMap<>();
        if (storageFile != null) {
            loadFromFile();
        }
    }

    public synchronized boolean register(String username, String password) {

        if (!isValidUsername(username) || !isValidPassword(password)) {
            return false;
        }

        if (users.containsKey(username)) {
            return false;
        }

        StoredCredential credential = hashPassword(password);
        users.put(username, credential);
        appendToFile(username, credential);

        return true;
    }

    public synchronized String login(String username, String password) {

        if (!isValidUsername(username) || !isValidPassword(password)) {
            return null;
        }

        long now = System.currentTimeMillis();
        FailedLoginTracker tracker = failedLogins.get(username);
        if (tracker != null && now < tracker.lockedUntil) {
            return null;
        }

        StoredCredential stored = users.get(username);

        if (stored == null || !verifyPassword(password, stored)) {
            recordFailedLogin(username, now);
            return null;
        }

        failedLogins.remove(username);

        // Transparently upgrade legacy SHA-256 credentials to PBKDF2 on login
        if (!stored.hash.startsWith(PBKDF2_PREFIX)) {
            StoredCredential upgraded = hashPassword(password);
            users.put(username, upgraded);
            rewriteAllUsersToFile();
        }

        pruneExpiredSessions(now);
        String sessionId = UUID.randomUUID().toString();

        sessions.put(sessionId, new Session(username));

        return sessionId;
    }

    private void recordFailedLogin(String username, long now) {
        FailedLoginTracker tracker = failedLogins.computeIfAbsent(username, k -> new FailedLoginTracker());
        if (now >= tracker.lockedUntil && tracker.attempts >= MAX_FAILED_LOGINS) {
            tracker.attempts = 0;
        }
        tracker.attempts++;
        if (tracker.attempts >= MAX_FAILED_LOGINS) {
            tracker.lockedUntil = now + LOGIN_LOCKOUT_MILLIS;
        }
    }

    private void pruneExpiredSessions(long now) {
        sessions.entrySet().removeIf(entry -> now - entry.getValue().lastActive > SESSION_TTL_MILLIS);
    }

    public synchronized boolean logout(String sessionId) {
        return sessions.remove(sessionId) != null;
    }

    /**
     * Returns the username for a session, or null if the session
     * doesn't exist or has expired. Touches the session's activity
     * timestamp on every successful lookup.
     */
    public String getUsername(String sessionId) {

        Session session = getLiveSession(sessionId);

        return session == null ? null : session.username;
    }

    public boolean isLoggedIn(String sessionId) {
        return getLiveSession(sessionId) != null;
    }

    private Session getLiveSession(String sessionId) {

        if (sessionId == null) {
            return null;
        }

        Session session = sessions.get(sessionId);

        if (session == null) {
            return null;
        }

        if (System.currentTimeMillis() - session.lastActive > SESSION_TTL_MILLIS) {
            sessions.remove(sessionId);
            return null;
        }

        session.lastActive = System.currentTimeMillis();

        return session;
    }

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null
                && password.length() >= MIN_PASSWORD_LENGTH
                && password.length() <= MAX_PASSWORD_LENGTH
                && !password.contains("|");
    }

    // ------------------------------------------------------------------
    // Password hashing: salted PBKDF2WithHmacSHA256 (65,536 iterations,
    // 256-bit key) using Java's built-in JCA provider, with fallback
    // verification and transparent upgrade for any legacy SHA-256 hashes.
    // ------------------------------------------------------------------

    private StoredCredential hashPassword(String password) {

        byte[] saltBytes = new byte[16];
        RANDOM.nextBytes(saltBytes);

        String salt = Base64.getEncoder().encodeToString(saltBytes);
        String derived = pbkdf2(password, saltBytes, PBKDF2_ITERATIONS);

        return new StoredCredential(salt, PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$" + derived);
    }

    private boolean verifyPassword(String password, StoredCredential stored) {
        if (stored.hash.startsWith(PBKDF2_PREFIX)) {
            String[] parts = stored.hash.split("\\$", 3);
            if (parts.length != 3) {
                return false;
            }
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] saltBytes = Base64.getDecoder().decode(stored.salt);
                String candidate = pbkdf2(password, saltBytes, iterations);
                return constantTimeEquals(candidate, parts[2]);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        String candidate = sha256(stored.salt + password);
        return constantTimeEquals(candidate, stored.hash);
    }

    private String pbkdf2(String password, byte[] saltBytes, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, iterations, PBKDF2_KEY_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] derived = skf.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(derived);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", e);
        }
    }

    private String sha256(String input) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed present on every JVM.
            throw new IllegalStateException(e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {

        if (a.length() != b.length()) {
            return false;
        }

        int diff = 0;

        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }

        return diff == 0;
    }

    private void loadFromFile() {
        if (!Files.exists(storageFile)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(storageFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null || line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|", 3);
                if (parts.length == 3 && isValidUsername(parts[0])
                        && !parts[1].isEmpty() && !parts[2].isEmpty()) {
                    users.put(parts[0], new StoredCredential(parts[1], parts[2]));
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: could not load persisted accounts from " + storageFile + ": " + e.getMessage());
        }
    }

    private void appendToFile(String username, StoredCredential cred) {
        if (storageFile == null) {
            return;
        }
        try {
            Path parent = storageFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String entry = username + "|" + cred.salt + "|" + cred.hash + System.lineSeparator();
            Files.writeString(storageFile, entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Warning: could not persist account to " + storageFile + ": " + e.getMessage());
        }
    }

    private void rewriteAllUsersToFile() {
        if (storageFile == null) {
            return;
        }
        try {
            Path parent = storageFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, StoredCredential> e : users.entrySet()) {
                sb.append(e.getKey()).append("|")
                        .append(e.getValue().salt).append("|")
                        .append(e.getValue().hash).append(System.lineSeparator());
            }
            Files.writeString(storageFile, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Warning: could not update persisted accounts in " + storageFile + ": " + e.getMessage());
        }
    }

    public boolean usesPbkdf2(String username) {
        StoredCredential cred = users.get(username);
        return cred != null && cred.hash.startsWith(PBKDF2_PREFIX);
    }

    public int getUserCount() {
        return users.size();
    }

    public int getActiveSessionCount() {
        return sessions.size();
    }
}
