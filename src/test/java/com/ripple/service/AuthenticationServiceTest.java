package com.ripple.service;

import com.ripple.TestDatabase;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests who can log in and what the others are told. */
class AuthenticationServiceTest {

    private static final String WRONG = "Wrong username or password";
    private static final String DEACTIVATED = "This account is deactivated. Ask an Admin to activate it";

    @TempDir
    Path tempDir;

    private final PasswordHasher hasher = new PasswordHasher(1_000);
    private UserRepository users;
    private AuthenticationService authentication;
    private User admin;

    @BeforeEach
    void setUp() {
        users = new UserRepository(TestDatabase.create(tempDir));
        authentication = new AuthenticationService(users, hasher);
        admin = addUser("admin", "right-pass", true);
    }

    private User addUser(String username, String password, boolean active) {
        return users.insert(new User(0, username, UserRole.ADMIN, active), hasher.hash(password.toCharArray()));
    }

    private String refusal(String username, String password) {
        return assertThrows(ValidationException.class,
                () -> authentication.authenticate(username, password.toCharArray())).getMessage();
    }

    @Test
    void theRightPasswordReturnsTheUser() {
        assertEquals(admin, authentication.authenticate("admin", "right-pass".toCharArray()));
    }

    @Test
    void aWrongPasswordAndAnUnknownUserGetTheSameMessage() {
        assertEquals(WRONG, refusal("admin", "wrong-pass"));
        assertEquals(WRONG, refusal("nobody", "right-pass"));
        assertEquals(WRONG, refusal("", ""));
        assertEquals(WRONG, refusal(null, "right-pass"));
    }

    @Test
    void aDeactivatedUserCantLogIn() {
        addUser("old", "right-pass", false);

        assertEquals(DEACTIVATED, refusal("old", "right-pass"));
        assertEquals(WRONG, refusal("old", "wrong-pass")); // doesn't reveal that the account exists
    }

    @Test
    void theUsernameIgnoresCaseAndSpaces() {
        assertEquals(admin, authentication.authenticate(" ADMIN ", "right-pass".toCharArray()));
    }

    @Test
    void spacesInAPasswordCount() {
        User sara = addUser("sara", " spaced pw ", true);

        assertEquals(sara, authentication.authenticate("sara", " spaced pw ".toCharArray()));
        assertEquals(WRONG, refusal("sara", "spaced pw"));
    }
}
