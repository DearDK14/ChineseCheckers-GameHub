package tests;

import server.ClientHandler;
import server.authentication.AuthManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;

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

        String recPwMasked = ClientHandler.sanitizeForLog("RECOVER_PASSWORD|alice_1|Fluffy|NewPass99");
        assertEquals("recover password log should mask answer and new password",
                "RECOVER_PASSWORD|alice_1|***", recPwMasked);
        assertFalse("recover password log must not leak answer", recPwMasked.contains("Fluffy"));
        assertFalse("recover password log must not leak new password", recPwMasked.contains("NewPass99"));

        String setRecMasked = ClientHandler.sanitizeForLog("SET_RECOVERY|What pet?|Fluffy");
        assertEquals("set recovery log should mask question and answer", "SET_RECOVERY|***", setRecMasked);
        assertFalse("set recovery log must not leak answer", setRecMasked.contains("Fluffy"));

        String recAcctMasked = ClientHandler.sanitizeForLog("RECOVER_ACCOUNT|What pet?|Fluffy");
        assertEquals("recover account log should mask answer", "RECOVER_ACCOUNT|***", recAcctMasked);
        assertFalse("recover account log must not leak answer", recAcctMasked.contains("Fluffy"));
    }

    public void testSecurityQuestionRecoveryAndPersistence() throws Exception {
        Path tempFile = Files.createTempFile("cc-recovery-", ".db");
        try {
            AuthManager first = new AuthManager(tempFile);
            assertTrue("registration with security question should succeed",
                    first.register("rec_user", "OldPass!1", "What was the name of your first pet?", "Fluffy"));
            assertEquals("recovery question should be retrievable",
                    "What was the name of your first pet?", first.getRecoveryQuestion("rec_user"));

            // Case-insensitive and trimmed account recovery
            List<String> matches = first.recoverAccountUsernames("  what was the name of your first pet? ", "  fluffy ");
            assertEquals("should find exactly one matching account", 1, matches.size());
            assertEquals("matched username should be rec_user", "rec_user", matches.get(0));

            // Wrong answer rejected
            assertFalse("wrong security answer must fail password reset",
                    first.recoverPassword("rec_user", "WrongPet", "NewPass!2"));

            // Correct answer resets password and clears old sessions
            String oldSid = first.login("rec_user", "OldPass!1");
            assertNotNull("old password works before reset", oldSid);
            assertTrue("correct security answer should reset password",
                    first.recoverPassword("rec_user", "FLUFFY", "NewPass!2"));
            assertNull("old session must be invalidated after password reset", first.getUsername(oldSid));
            assertNull("old password must no longer work", first.login("rec_user", "OldPass!1"));
            assertNotNull("new password must work", first.login("rec_user", "NewPass!2"));

            // Reload from disk and verify legacy upgrade via setRecoveryQuestion
            AuthManager reloaded = new AuthManager(tempFile);
            assertEquals("persisted security question should survive restart",
                    "What was the name of your first pet?", reloaded.getRecoveryQuestion("rec_user"));
            assertNotNull("reset password should survive restart", reloaded.login("rec_user", "NewPass!2"));

            assertTrue("legacy user without recovery question can register",
                    reloaded.register("legacy_rec", "Pass1234"));
            assertNull("legacy user initially has no question", reloaded.getRecoveryQuestion("legacy_rec"));
            String legacySid = reloaded.login("legacy_rec", "Pass1234");
            assertTrue("logged-in user can add a security question",
                    reloaded.setRecoveryQuestion(legacySid, "What city were you born in?", "Chennai"));

            AuthManager afterUpdate = new AuthManager(tempFile);
            assertEquals("updated security question should persist",
                    "What city were you born in?", afterUpdate.getRecoveryQuestion("legacy_rec"));
            assertTrue("newly added security question enables password recovery",
                    afterUpdate.recoverPassword("legacy_rec", "chennai", "ResetPass99"));
            assertNotNull("recovered password works after reload", afterUpdate.login("legacy_rec", "ResetPass99"));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
