package com.ripple.proxy;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.service.Session;
import com.ripple.service.UserManagement;
import com.ripple.service.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the proxy passes an Admin's calls on and stops everyone else before the real service. */
class UserManagementProxyTest {

    private static final User ADMIN = new User(1, "admin", UserRole.ADMIN, true);
    private static final User STAFF = new User(2, "sara", UserRole.STAFF, true);
    private static final char[] PASSWORD = "good-pass".toCharArray();

    /** A real subject that writes down its calls instead of using the database. */
    private static class RecordingUsers implements UserManagement {
        private final List<String> calls = new ArrayList<>();
        private final List<User> list = List.of(ADMIN, STAFF);

        @Override
        public List<User> listUsers() {
            calls.add("list");
            return list;
        }

        @Override
        public User addUser(String username, char[] password, UserRole role) {
            calls.add("add " + username + " " + new String(password) + " " + role.name());
            return STAFF;
        }

        @Override
        public User changeRole(int userId, UserRole role) {
            calls.add("role " + userId + " " + role.name());
            return STAFF;
        }

        @Override
        public User setActive(int userId, boolean active) {
            calls.add("active " + userId + " " + active);
            return STAFF;
        }

        @Override
        public void resetPassword(int userId, char[] newPassword) {
            calls.add("password " + userId + " " + new String(newPassword));
        }
    }

    private final RecordingUsers real = new RecordingUsers();
    private final Session session = new Session();
    private final UserManagement proxy = new UserManagementProxy(real, session);

    /** Every method of the interface. */
    private List<Executable> allCalls() {
        return List.of(
                proxy::listUsers,
                () -> proxy.addUser("mona", PASSWORD, UserRole.STAFF),
                () -> proxy.changeRole(2, UserRole.ADMIN),
                () -> proxy.setActive(2, false),
                () -> proxy.resetPassword(2, PASSWORD));
    }

    private void assertEverythingIsRefused() {
        for (Executable call : allCalls()) {
            assertEquals("Only an Admin can manage users.",
                    assertThrows(ValidationException.class, call).getMessage());
        }
        assertTrue(real.calls.isEmpty(), "the real service was called: " + real.calls);
    }

    @Test
    void anAdminsCallsArePassedOn() {
        session.logIn(ADMIN);

        assertSame(real.list, proxy.listUsers());
        assertSame(STAFF, proxy.addUser("mona", PASSWORD, UserRole.STAFF));
        assertSame(STAFF, proxy.changeRole(2, UserRole.ADMIN));
        assertSame(STAFF, proxy.setActive(2, false));
        proxy.resetPassword(2, PASSWORD);

        assertEquals(List.of("list", "add mona good-pass STAFF", "role 2 ADMIN", "active 2 false",
                "password 2 good-pass"), real.calls);
    }

    @Test
    void staffAreRefusedAndTheRealServiceIsNeverCalled() {
        session.logIn(STAFF);

        assertEverythingIsRefused();
    }

    @Test
    void someoneLoggedOutIsRefused() {
        assertEverythingIsRefused();
    }

    @Test
    void theSessionIsCheckedOnEveryCall() {
        session.logIn(ADMIN);
        proxy.listUsers();

        session.logIn(STAFF);
        assertThrows(ValidationException.class, proxy::listUsers);

        assertEquals(1, real.calls.size());
    }

    @Test
    void aRefusalIsLoggedWithoutThePassword() {
        session.logIn(STAFF);
        assertThrows(ValidationException.class, () -> proxy.addUser("mona", PASSWORD, UserRole.ADMIN));
        assertTrue(lastLogLine().endsWith("Refused: sara tried to add a user"), lastLogLine());
        assertFalse(lastLogLine().contains("good-pass"));

        session.logOut();
        assertThrows(ValidationException.class, proxy::listUsers);
        assertTrue(lastLogLine().endsWith("Refused: nobody logged in tried to list the users"), lastLogLine());
    }

    private static String lastLogLine() {
        return ApplicationLogger.getInstance().getRecentEntries(1).get(0);
    }
}
