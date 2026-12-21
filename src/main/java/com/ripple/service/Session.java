package com.ripple.service;

import com.ripple.model.User;
import com.ripple.model.UserRole;

import java.util.Optional;

/** Holds the logged-in user. Not a Singleton, so each test has its own. */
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
     * Call after a user changes. If it's the logged-in user, updates their role,
     * or logs them out if they were deactivated.
     */
    public void userChanged(User updated) {
        if (user == null || user.id() != updated.id()) {
            return;
        }
        user = updated.active() ? updated : null;
    }
}
