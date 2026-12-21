package com.ripple.controller;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.service.Session;
import com.ripple.service.UserManagement;
import com.ripple.service.ValidationException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Controller for the Users screen. Proxy pattern: the Client.
 * It only knows {@link UserManagement}, so it can't tell that it talks to the proxy.
 */
public class UserController {

    private final UserManagement users;
    private final Session session;

    /** Creates the controller. */
    public UserController(UserManagement users, Session session) {
        this.users = users;
        this.session = session;
    }

    /** All users, or an empty list when the logged-in user isn't allowed to see them. */
    public List<User> listUsers() {
        try {
            return users.listUsers();
        } catch (ValidationException e) {
            return List.of();
        }
    }

    /** Adds a user. */
    public Result addUser(String username, char[] password, UserRole role) {
        return run(() -> {
            User added = users.addUser(username, password, role);
            return "User '" + added.username() + "' added as " + added.role().getLabel() + ".";
        });
    }

    /** Makes a user Admin or Staff. */
    public Result changeRole(int userId, UserRole role) {
        return run(() -> {
            User changed = users.changeRole(userId, role);
            return "'" + changed.username() + "' is now " + changed.role().getLabel() + "." + updateSession(changed);
        });
    }

    /** Activates or deactivates a user. */
    public Result setActive(int userId, boolean active) {
        return run(() -> {
            User changed = users.setActive(userId, active);
            String state = changed.active() ? "is active again." : "is deactivated and can't log in.";
            return "'" + changed.username() + "' " + state + updateSession(changed);
        });
    }

    /** Gives a user a new password. */
    public Result resetPassword(int userId, char[] newPassword) {
        return run(() -> {
            users.resetPassword(userId, newPassword);
            return "The password was changed.";
        });
    }

    /**
     * Tells the session about the change. Only an Admin gets this far, so if there is no Admin
     * logged in afterwards, they just changed themselves.
     */
    private String updateSession(User changed) {
        session.userChanged(changed);
        return session.isAdmin() ? "" : " You can no longer manage users.";
    }

    /** Runs an action that returns the success message, and turns errors into a red message. */
    private static Result run(Supplier<String> action) {
        try {
            return Result.ok(action.get());
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage() + " (" + e.getCause() + ")");
            return Result.fail("Could not save the change. Details are in logs/ripple.log.");
        }
    }
}
