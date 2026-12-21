package com.ripple.service;

import com.ripple.TestDatabase;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the user rules: usernames, passwords, the last active Admin and the demo account. */
class UserServiceTest {

    private static final String PASSWORD = "good-pass";

    @TempDir
    Path tempDir;

    private UserRepository users;
    private UserService service;
    private AuthenticationService authentication;

    @BeforeEach
    void setUp() {
        PasswordHasher hasher = new PasswordHasher(1_000);
        users = new UserRepository(TestDatabase.create(tempDir));
        service = new UserService(users, hasher);
        authentication = new AuthenticationService(users, hasher);
    }

    private User add(String username, UserRole role) {
        return service.addUser(username, PASSWORD.toCharArray(), role);
    }

    private static String refusal(Executable action) {
        return assertThrows(ValidationException.class, action).getMessage();
    }

    @Test
    void aNewUserIsActiveAndCanLogIn() {
        User sara = add(" sara ", UserRole.STAFF);

        assertEquals("sara", sara.username()); // spaces around the name are removed
        assertTrue(sara.active());
        assertEquals(List.of(sara), service.listUsers());
        assertEquals(sara, authentication.authenticate("sara", PASSWORD.toCharArray()));
    }

    @Test
    void duplicateUsernamesAreRefusedIgnoringCase() {
        add("sara", UserRole.STAFF);

        assertEquals("The username 'SARA' is already taken", refusal(() -> add("SARA ", UserRole.ADMIN)));
        assertEquals(1, users.count());
    }

    @Test
    void badUsernamesSaveNothing() {
        for (String bad : new String[]{null, "", "   ", "ab", "a b c", "sara!", "سارة", "a".repeat(31)}) {
            assertEquals("Username must be 3 to 30 letters, digits, dots, dashes or underscores",
                    refusal(() -> add(bad, UserRole.STAFF)), "should refuse '" + bad + "'");
        }
        assertEquals(0, users.count());
        add("abc", UserRole.STAFF);
        add("a".repeat(30), UserRole.STAFF);
        assertEquals(2, users.count());
    }

    @Test
    void badPasswordsSaveNothing() {
        for (String bad : new String[]{"", "7-chars", "x".repeat(101)}) {
            assertEquals("Password must be between 8 and 100 characters",
                    refusal(() -> service.addUser("sara", bad.toCharArray(), UserRole.STAFF)));
        }
        assertEquals(0, users.count());
    }

    @Test
    void theLastActiveAdminCantBeDemotedOrDeactivated() {
        User admin = add("admin", UserRole.ADMIN);
        add("sara", UserRole.STAFF);
        String message = "'admin' is the last active Admin and must stay an active Admin";

        assertEquals(message, refusal(() -> service.changeRole(admin.id(), UserRole.STAFF)));
        assertEquals(message, refusal(() -> service.setActive(admin.id(), false)));

        assertEquals(Optional.of(admin), users.findById(admin.id()));
    }

    @Test
    void aDeactivatedAdminDoesntCountAsAnotherAdmin() {
        User admin = add("admin", UserRole.ADMIN);
        User old = add("old", UserRole.ADMIN);
        service.setActive(old.id(), false);

        assertThrows(ValidationException.class, () -> service.changeRole(admin.id(), UserRole.STAFF));
        assertThrows(ValidationException.class, () -> service.setActive(admin.id(), false));

        // the deactivated one isn't protected, one active Admin is still left
        assertEquals(UserRole.STAFF, service.changeRole(old.id(), UserRole.STAFF).role());
    }

    @Test
    void withTwoActiveAdminsOneCanBeDemotedOrDeactivated() {
        User first = add("first", UserRole.ADMIN);
        User second = add("second", UserRole.ADMIN);

        User demoted = service.changeRole(first.id(), UserRole.STAFF);
        assertEquals(new User(first.id(), "first", UserRole.STAFF, true), demoted);
        assertEquals(Optional.of(demoted), users.findById(first.id()));

        service.changeRole(first.id(), UserRole.ADMIN);
        assertFalse(service.setActive(second.id(), false).active());
    }

    @Test
    void aDeactivatedUserCanBeActivatedAgain() {
        User sara = add("sara", UserRole.STAFF);
        service.setActive(sara.id(), false);
        assertThrows(ValidationException.class,
                () -> authentication.authenticate("sara", PASSWORD.toCharArray()));

        service.setActive(sara.id(), true);

        assertEquals(sara, authentication.authenticate("sara", PASSWORD.toCharArray()));
    }

    @Test
    void resetPasswordReplacesTheOldOne() {
        User sara = add("sara", UserRole.STAFF);

        assertThrows(ValidationException.class, () -> service.resetPassword(sara.id(), "short".toCharArray()));
        assertEquals(sara, authentication.authenticate("sara", PASSWORD.toCharArray())); // unchanged

        service.resetPassword(sara.id(), "new-password".toCharArray());

        assertEquals(sara, authentication.authenticate("sara", "new-password".toCharArray()));
        assertThrows(ValidationException.class,
                () -> authentication.authenticate("sara", PASSWORD.toCharArray()));
    }

    @Test
    void changingAUserThatDoesntExistIsRefused() {
        String message = "That user no longer exists";

        assertEquals(message, refusal(() -> service.changeRole(999, UserRole.ADMIN)));
        assertEquals(message, refusal(() -> service.setActive(999, true)));
        assertEquals(message, refusal(() -> service.resetPassword(999, PASSWORD.toCharArray())));
    }

    @Test
    void theDemoAdminIsCreatedOnlyOnce() {
        assertTrue(service.createDemoAdminIfNoUsers());
        assertTrue(authentication.authenticate("admin", "admin123".toCharArray()).role() == UserRole.ADMIN);

        assertFalse(service.createDemoAdminIfNoUsers());
        assertEquals(1, users.count());
    }

    @Test
    void theDemoAdminIsNotCreatedWhenAnyUserExists() {
        User mona = add("mona", UserRole.STAFF);
        service.setActive(mona.id(), false);

        assertFalse(service.createDemoAdminIfNoUsers());

        assertEquals(1, users.count());
    }

    @Test
    void changesAreLoggedWithoutPasswords() {
        User sara = add("sara", UserRole.STAFF);
        assertTrue(lastLogLine().endsWith("User 'sara' added as Staff"));

        service.resetPassword(sara.id(), "new-password".toCharArray());
        assertTrue(lastLogLine().endsWith("Password reset for user 'sara'"));

        assertTrue(ApplicationLogger.getInstance().getRecentEntries(2).stream()
                .noneMatch(line -> line.contains(PASSWORD) || line.contains("new-password")));
    }

    private static String lastLogLine() {
        return ApplicationLogger.getInstance().getRecentEntries(1).get(0);
    }
}
