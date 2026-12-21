package com.ripple.controller;

import com.ripple.TestDatabase;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.proxy.UserManagementProxy;
import com.ripple.repository.UserRepository;
import com.ripple.service.PasswordHasher;
import com.ripple.service.Session;
import com.ripple.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the messages of the Users screen, with the real service behind the proxy. */
class UserControllerTest {

    @TempDir
    Path tempDir;

    private final Session session = new Session();
    private UserRepository repository;
    private UserController controller;
    private User admin;

    @BeforeEach
    void setUp() {
        repository = new UserRepository(TestDatabase.create(tempDir));
        UserService service = new UserService(repository, new PasswordHasher(1_000));
        admin = service.addUser("admin", password(), UserRole.ADMIN);
        controller = new UserController(new UserManagementProxy(service, session), session);
        session.logIn(admin);
    }

    private static char[] password() {
        return "good-pass".toCharArray();
    }

    private User find(String username) {
        return repository.findByUsername(username).orElseThrow();
    }

    @Test
    void anAdminCanAddAndChangeUsers() {
        assertEquals(Result.ok("User 'sara' added as Staff."),
                controller.addUser(" sara ", password(), UserRole.STAFF));
        int id = find("sara").id();

        assertEquals(Result.ok("'sara' is now Admin."), controller.changeRole(id, UserRole.ADMIN));
        assertEquals(Result.ok("'sara' is deactivated and can't log in."), controller.setActive(id, false));
        assertEquals(Result.ok("'sara' is active again."), controller.setActive(id, true));
        assertEquals(Result.ok("The password was changed."), controller.resetPassword(id, password()));

        assertEquals(List.of("admin", "sara"), controller.listUsers().stream().map(User::username).toList());
        assertTrue(session.isAdmin()); // changing someone else doesn't touch the session
    }

    @Test
    void brokenRulesShowARedMessageAndSaveNothing() {
        assertFalse(controller.addUser("ADMIN", password(), UserRole.STAFF).success());
        assertFalse(controller.addUser("sara", "short".toCharArray(), UserRole.STAFF).success());
        assertFalse(controller.resetPassword(999, password()).success());

        Result lastAdmin = controller.changeRole(admin.id(), UserRole.STAFF);
        assertEquals(Result.fail("'admin' is the last active Admin and must stay an active Admin"), lastAdmin);
        assertFalse(controller.setActive(admin.id(), false).success());

        assertEquals(List.of(admin), repository.findAll());
        assertTrue(session.isAdmin());
    }

    @Test
    void staffAreRefusedAndNothingChanges() {
        controller.addUser("sara", password(), UserRole.STAFF);
        session.logIn(find("sara"));
        Result refused = Result.fail("Only an Admin can manage users.");

        assertEquals(refused, controller.addUser("mona", password(), UserRole.ADMIN));
        assertEquals(refused, controller.changeRole(find("sara").id(), UserRole.ADMIN));
        assertEquals(refused, controller.setActive(admin.id(), false));
        assertEquals(refused, controller.resetPassword(admin.id(), password()));
        assertEquals(List.of(), controller.listUsers());

        assertEquals(List.of(admin, find("sara")), repository.findAll());
        assertEquals(UserRole.STAFF, find("sara").role());
    }

    @Test
    void anAdminWhoDemotesThemselvesLosesAccessAtOnce() {
        controller.addUser("second", password(), UserRole.ADMIN);

        assertEquals(Result.ok("'admin' is now Staff. You can no longer manage users."),
                controller.changeRole(admin.id(), UserRole.STAFF));

        assertFalse(session.isAdmin());
        assertFalse(controller.addUser("mona", password(), UserRole.STAFF).success());
    }

    @Test
    void anAdminWhoDeactivatesThemselvesLosesAccessAtOnce() {
        controller.addUser("second", password(), UserRole.ADMIN);

        assertTrue(controller.setActive(admin.id(), false).message().endsWith("You can no longer manage users."));

        assertFalse(session.isLoggedIn());
        assertFalse(controller.setActive(admin.id(), true).success());
    }

    @Test
    void aDatabaseErrorBecomesARedMessage() {
        UserService broken = new UserService(null, null) {
            @Override
            public User addUser(String username, char[] password, UserRole role) {
                throw new IllegalStateException("Database error: disk full");
            }
        };

        assertEquals(Result.fail("Could not save the change. Details are in logs/ripple.log."),
                new UserController(broken, session).addUser("sara", password(), UserRole.STAFF));
    }
}
