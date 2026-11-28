package tests;

import server.ClientHandler;
import server.authentication.AuthManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;

import static tests.SimpleTest.*;

public class AuthManagerTest {

    public void testRegisterAndLoginHappyPath() {

        AuthManager auth = new AuthManager();

        assertTrue("registration should succeed", auth.register("alice_1", "hunter22"));

        String sessionId = auth.login("alice_1", "hunter22");

        assertNotNull("login should return a session id", sessionId);
        assertEquals("session should resolve to the right username", "alice_1", auth.getUsername(sessionId));
    }

    public void testCannotRegisterDuplicateUsername() {

        AuthManager auth = new AuthManager();

        auth.register("dup_user", "password1");

        assertFalse("duplicate username should be rejected", auth.register("dup_user", "password2"));
    }

    public void testLoginFailsWithWrongPassword() {

        AuthManager auth = new AuthManager();

        auth.register("bob_2", "correctpw");

        assertNull("login with the wrong password should fail", auth.login("bob_2", "wrongpw"));
    }

    public void testUsernameValidationRejectsBadInput() {

        assertFalse("usernames under 3 chars should be rejected", AuthManager.isValidUsername("ab"));
        assertFalse("usernames with spaces should be rejected", AuthManager.isValidUsername("bad name"));
        assertFalse("usernames with a pipe should be rejected (breaks the wire protocol)",
                AuthManager.isValidUsername("bad|name"));
        assertTrue("a normal alphanumeric username should be accepted", AuthManager.isValidUsername("good_user1"));
    }

    public void testPasswordValidationRejectsBadInput() {

        assertFalse("passwords under 4 chars should be rejected", AuthManager.isValidPassword("abc"));
        assertFalse("passwords containing a pipe should be rejected", AuthManager.isValidPassword("ab|cd"));
        assertTrue("a normal password should be accepted", AuthManager.isValidPassword("goodpassword"));
    }

    public void testLogoutInvalidatesSession() {

        AuthManager auth = new AuthManager();

        auth.register("carol_3", "password1");
        String sessionId = auth.login("carol_3", "password1");

        assertTrue("logout should succeed for a valid session", auth.logout(sessionId));
        assertNull("username lookup should fail after logout", auth.getUsername(sessionId));
        assertFalse("isLoggedIn should be false after logout", auth.isLoggedIn(sessionId));
    }

    public void testTwoUsersWithSamePasswordGetIndependentSessions() {

        AuthManager auth = new AuthManager();

        auth.register("dave_4", "samepassword");
        auth.register("erin_5", "samepassword");

        String daveSession = auth.login("dave_4", "samepassword");
        String erinSession = auth.login("erin_5", "samepassword");

        assertNotNull("dave should be able to log in", daveSession);
        assertNotNull("erin should be able to log in", erinSession);
        assertFalse("sessions should be distinct", daveSession.equals(erinSession));
    }

    public void testPersistenceAcrossRestarts() throws Exception {

        Path tempFile = Files.createTempFile("cc-accounts-", ".db");
        try {
            AuthManager first = new AuthManager(tempFile);
            assertTrue("persisted registration should succeed", first.register("persist_u", "secret123"));
            assertFalse("duplicate persisted registration should fail", first.register("persist_u", "otherpass"));

            AuthManager restarted = new AuthManager(tempFile);
            assertEquals("restarted manager should load user count", 1, restarted.getUserCount());
            assertNotNull("restarted manager should authenticate persisted user",
                    restarted.login("persist_u", "secret123"));
            assertNull("restarted manager should reject wrong password",
                    restarted.login("persist_u", "wrongpass"));
            assertFalse("restarted manager should reject duplicate registration",
                    restarted.register("persist_u", "newpass"));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    public void testPbkdf2HashingAndLegacySha256Upgrade() throws Exception {
        AuthManager mem = new AuthManager();
        assertTrue("PBKDF2 registration should succeed", mem.register("pbk_user", "StrongPass!1"));
        assertTrue("newly registered account must use PBKDF2", mem.usesPbkdf2("pbk_user"));

        Path tempFile = Files.createTempFile("cc-legacy-", ".db");
        try {
            String salt = Base64.getEncoder().encodeToString("0123456789abcdef".getBytes(StandardCharsets.UTF_8));
            byte[] shaBytes = MessageDigest.getInstance("SHA-256")
                    .digest((salt + "legacyPass99").getBytes(StandardCharsets.UTF_8));
            String legacyHash = Base64.getEncoder().encodeToString(shaBytes);
            Files.writeString(tempFile, "legacy_u|" + salt + "|" + legacyHash + System.lineSeparator(),
                    StandardCharsets.UTF_8);

            AuthManager auth = new AuthManager(tempFile);
            assertFalse("loaded legacy hash starts non-PBKDF2", auth.usesPbkdf2("legacy_u"));
            assertNotNull("legacy password should still authenticate", auth.login("legacy_u", "legacyPass99"));
            assertTrue("successful login should upgrade hash to PBKDF2", auth.usesPbkdf2("legacy_u"));

            AuthManager reloaded = new AuthManager(tempFile);
            assertTrue("reloaded account file should preserve upgraded PBKDF2 hash", reloaded.usesPbkdf2("legacy_u"));
            assertNotNull("upgraded password should log in cleanly", reloaded.login("legacy_u", "legacyPass99"));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    public void testFailedLoginLockout() {
        AuthManager auth = new AuthManager();
        auth.register("lock_u", "rightPass1");

        for (int i = 0; i < 8; i++) {
            assertNull("wrong password should fail", auth.login("lock_u", "wrongPass" + i));
        }
        assertNull("account should be temporarily locked out even with valid password",
                auth.login("lock_u", "rightPass1"));
    }

    public void testServerLogSanitizationMasksSecrets() {
        String loginMasked = ClientHandler.sanitizeForLog("LOGIN|alice_1|SuperSecret99");
        assertEquals("login log should mask password", "LOGIN|alice_1|***", loginMasked);
        assertFalse("login log must not contain password", loginMasked.contains("SuperSecret99"));

        String regMasked = ClientHandler.sanitizeForLog("REGISTER|bob_2|MyPass!23");
        assertEquals("register log should mask password", "REGISTER|bob_2|***", regMasked);
        assertFalse("register log must not contain password", regMasked.contains("MyPass!23"));

        String resumeMasked = ClientHandler.sanitizeForLog("RESUME|1234-5678-secret-session");
        assertEquals("resume log should mask session token", "RESUME|***", resumeMasked);
        assertFalse("resume log must not contain session token", resumeMasked.contains("secret-session"));

        String moveLog = ClientHandler.sanitizeForLog("MOVE|ROOM1|3|9|4|10");
        assertEquals("non-secret move command should stay readable", "MOVE|ROOM1|3|9|4|10", moveLog);
    }
}
