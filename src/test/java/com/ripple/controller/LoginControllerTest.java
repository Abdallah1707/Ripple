package com.ripple.controller;

import com.ripple.TestDatabase;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.repository.UserRepository;
import com.ripple.service.AuthenticationService;
import com.ripple.service.PasswordHasher;
import com.ripple.service.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that a good login fills the session, and a bad one only shows a message. */
class LoginControllerTest {

    @TempDir
    Path tempDir;

    private final Session session = new Session();
    private LoginController controller;
    private User sara;

    @BeforeEach
    void setUp() {
        PasswordHasher hasher = new PasswordHasher(1_000);
        UserRepository users = new UserRepository(TestDatabase.create(tempDir));
        sara = users.insert(new User(0, "sara", UserRole.STAFF, true), hasher.hash("good-pass".toCharArray()));
        controller = new LoginController(new AuthenticationService(users, hasher), session);
    }

    @Test
    void aGoodLoginFillsTheSession() {
        assertEquals(Result.ok("Logged in as sara (Staff)."), controller.logIn("Sara", "good-pass".toCharArray()));

        assertEquals(Optional.of(sara), session.currentUser());
        assertTrue(lastLogLine().endsWith("sara logged in"), lastLogLine());
    }

    @Test
    void aBadLoginLeavesTheSessionEmpty() {
        assertEquals(Result.fail("Wrong username or password"), controller.logIn("sara", "nope".toCharArray()));

        assertFalse(session.isLoggedIn());
    }

    @Test
    void aFailedLoginIsLoggedWithoutWhatWasTyped() {
        // people sometimes type their password in the username field
        controller.logIn("my-secret-word", "typed-pass".toCharArray());

        assertTrue(lastLogLine().endsWith("A login attempt failed"), lastLogLine());
    }

    @Test
    void aDatabaseErrorBecomesARedMessage() {
        AuthenticationService broken = new AuthenticationService(null, null) {
            @Override
            public User authenticate(String username, char[] password) {
                throw new IllegalStateException("Database error: disk full");
            }
        };

        assertEquals(Result.fail("Could not log in. Details are in logs/ripple.log."),
                new LoginController(broken, session).logIn("sara", "good-pass".toCharArray()));
        assertFalse(session.isLoggedIn());
    }

    private static String lastLogLine() {
        return ApplicationLogger.getInstance().getRecentEntries(1).get(0);
    }
}
