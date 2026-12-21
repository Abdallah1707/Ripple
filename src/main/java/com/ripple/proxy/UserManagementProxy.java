package com.ripple.proxy;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.service.Session;
import com.ripple.service.UserManagement;
import com.ripple.service.ValidationException;

import java.util.List;

/**
 * Proxy pattern: the Proxy, used as a protection proxy.
 * It has the same interface as the real service and stands in front of it. Every call first checks
 * that an Admin is logged in, then goes to the real service, or is refused and logged.
 */
public class UserManagementProxy implements UserManagement {

    private final UserManagement realUsers;
    private final Session session;
    private final ApplicationLogger logger = ApplicationLogger.getInstance();

    /**
     * Creates the proxy.
     *
     * @param realUsers the real subject that does the work
     * @param session   says who is logged in
     */
    public UserManagementProxy(UserManagement realUsers, Session session) {
        this.realUsers = realUsers;
        this.session = session;
    }

    @Override
    public List<User> listUsers() {
        requireAdmin("list the users");
        return realUsers.listUsers();
    }

    @Override
    public User addUser(String username, char[] password, UserRole role) {
        requireAdmin("add a user");
        return realUsers.addUser(username, password, role);
    }

    @Override
    public User changeRole(int userId, UserRole role) {
        requireAdmin("change a role");
        return realUsers.changeRole(userId, role);
    }

    @Override
    public User setActive(int userId, boolean active) {
        requireAdmin("activate or deactivate a user");
        return realUsers.setActive(userId, active);
    }

    @Override
    public void resetPassword(int userId, char[] newPassword) {
        requireAdmin("reset a password");
        realUsers.resetPassword(userId, newPassword);
    }

    /** Checked on every call and never remembered, because the logged-in user can change. */
    private void requireAdmin(String action) {
        if (session.isAdmin()) {
            return;
        }
        String who = session.currentUser().map(User::username).orElse("nobody logged in");
        logger.info("Refused: " + who + " tried to " + action);
        throw new ValidationException("Only an Admin can manage users.");
    }
}
