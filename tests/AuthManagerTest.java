package tests;

import server.authentication.AuthManager;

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
}
