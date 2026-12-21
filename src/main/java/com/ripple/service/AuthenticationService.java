package com.ripple.service;

import com.ripple.model.User;
import com.ripple.repository.UserRepository;

import java.util.Optional;

/** Checks usernames and passwords at login. */
public class AuthenticationService {

    private final UserRepository users;
    private final PasswordHasher hasher;

    /** Creates the service. */
    public AuthenticationService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    /**
     * Returns the user, or throws {@link ValidationException} if the login is wrong
     * or the account is not active.
     */
    public User authenticate(String username, char[] password) {
        // only the name is trimmed, never the password
        Optional<User> found = users.findByUsername(username == null ? "" : username.trim());
        boolean matches = found.flatMap(user -> users.findPasswordHash(user.id()))
                .map(hash -> hasher.verify(password, hash))
                .orElse(false);
        if (!matches) {
            // same message for both, so nobody can guess usernames
            throw new ValidationException("Wrong username or password");
        }
        User user = found.get();
        if (!user.active()) {
            throw new ValidationException("This account is deactivated. Ask an Admin to activate it");
        }
        return user;
    }
}
