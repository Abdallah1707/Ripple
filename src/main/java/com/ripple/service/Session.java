package com.ripple.service;

import com.ripple.model.User;
import com.ripple.model.UserRole;

import java.util.Optional;

/**
 * Holds the user who is logged in.
 * Main creates one and passes it through constructors. It isn't a Singleton, so each test has its own.
 */
public class Session {

    /** Null when nobody is logged in. */
    private User user;

    /** Starts the session of a user. */
    public void logIn(User user) {
        this.user = user;
    }

    /** Ends the session. */
    public void logOut() {
        user = null;
    }

    /** The logged-in user, empty when nobody is. */
    public Optional<User> currentUser() {
        return Optional.ofNullable(user);
    }

    /** True if someone is logged in. */
    public boolean isLoggedIn() {
        return user != null;
    }

    /** True if the logged-in user is an Admin. */
    public boolean isAdmin() {
        return user != null && user.role() == UserRole.ADMIN;
    }

    /**
     * Call this after a user is changed. If it's the logged-in user, their new role counts at once,
     * and a deactivated user is logged out.
     */
    public void userChanged(User updated) {
        if (user == null || user.id() != updated.id()) {
            return;
        }
        user = updated.active() ? updated : null;
    }
}
