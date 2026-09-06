package server.authentication;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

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

    private static final SecureRandom RANDOM = new SecureRandom();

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

    private final Map<String, StoredCredential> users;
    private final Map<String, Session> sessions;

    public AuthManager() {
        users = new ConcurrentHashMap<>();
        sessions = new ConcurrentHashMap<>();
    }

    public synchronized boolean register(String username, String password) {

        if (!isValidUsername(username) || !isValidPassword(password)) {
            return false;
        }

        if (users.containsKey(username)) {
            return false;
        }

        users.put(username, hashPassword(password));

        return true;
    }

    public synchronized String login(String username, String password) {

        if (!isValidUsername(username) || !isValidPassword(password)) {
            return null;
        }

        StoredCredential stored = users.get(username);

        if (stored == null || !verifyPassword(password, stored)) {
            return null;
        }

        String sessionId = UUID.randomUUID().toString();

        sessions.put(sessionId, new Session(username));

        return sessionId;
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
    // Password hashing: salted single-round SHA-256 is intentionally
    // simple here (no external crypto libraries are reachable from
    // this sandbox), but it already ensures passwords are never
    // stored or logged in plain text and that two users with the same
    // password get different stored hashes. For a production
    // deployment, swap this for bcrypt/argon2 via a real crypto
    // dependency.
    // ------------------------------------------------------------------

    private StoredCredential hashPassword(String password) {

        byte[] saltBytes = new byte[16];
        RANDOM.nextBytes(saltBytes);

        String salt = Base64.getEncoder().encodeToString(saltBytes);
        String hash = sha256(salt + password);

        return new StoredCredential(salt, hash);
    }

    private boolean verifyPassword(String password, StoredCredential stored) {
        String candidate = sha256(stored.salt + password);
        return constantTimeEquals(candidate, stored.hash);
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

    public int getUserCount() {
        return users.size();
    }

    public int getActiveSessionCount() {
        return sessions.size();
    }
}
