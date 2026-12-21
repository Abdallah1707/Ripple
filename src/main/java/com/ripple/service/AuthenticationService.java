package com.ripple.service;

import com.ripple.model.User;
import com.ripple.repository.UserRepository;

import java.util.Optional;

/** Checks the username and password of someone who wants to log in. */
public class AuthenticationService {

    private final UserRepository users;
    private final PasswordHasher hasher;

    /** Creates the service. */
    public AuthenticationService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    /**
     * Returns the user if the password is right and the account is active.
     * Throws {@link ValidationException} otherwise.
     */
    public User authenticate(String username, char[] password) {
        // spaces around the name are ignored, but the password is never changed
        Optional<User> found = users.findByUsername(username == null ? "" : username.trim());
        boolean matches = found.flatMap(user -> users.findPasswordHash(user.id()))
                .map(hash -> hasher.verify(password, hash))
                .orElse(false);
        if (!matches) {
            // the same message for both cases, so nobody can find out which usernames exist
            throw new ValidationException("Wrong username or password");
        }
        User user = found.get();
        if (!user.active()) {
            throw new ValidationException("This account is deactivated. Ask an Admin to activate it");
        }
        return user;
    }
}
