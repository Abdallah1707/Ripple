package com.ripple.service;

import com.ripple.model.User;
import com.ripple.model.UserRole;

import java.util.List;

/**
 * Proxy pattern: the Subject. Everything that can be done to users.
 * The real service and its proxy both implement it, so the client can't tell which one it has.
 * A broken rule throws {@link ValidationException} and saves nothing.
 */
public interface UserManagement {

    /** All users sorted by username. */
    List<User> listUsers();

    /** Adds an active user. */
    User addUser(String username, char[] password, UserRole role);

    /** Makes a user Admin or Staff. Returns the changed user. */
    User changeRole(int userId, UserRole role);

    /** Activates or deactivates a user. Returns the changed user. */
    User setActive(int userId, boolean active);

    /** Gives a user a new password. */
    void resetPassword(int userId, char[] newPassword);
}
