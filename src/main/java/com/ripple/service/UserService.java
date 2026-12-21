package com.ripple.service;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import com.ripple.repository.UserRepository;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Proxy pattern: the Real Subject. Checks the user rules and saves the changes.
 * It doesn't check who is asking, that's the proxy's job.
 */
public class UserService implements UserManagement {

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,30}");
    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD = 100;

    /** Demo only. The README tells people to change this password. */
    private static final String DEMO_USERNAME = "admin";
    private static final String DEMO_PASSWORD = "admin123";

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final ApplicationLogger logger = ApplicationLogger.getInstance();

    /** Creates the service. */
    public UserService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    /**
     * Adds the demo Admin when there are no users at all, so someone can log in on the first run.
     * It isn't in {@link UserManagement}, because it runs before anyone can be logged in.
     * Returns true if it was added.
     */
    public boolean createDemoAdminIfNoUsers() {
        if (users.count() > 0) {
            return false;
        }
        addUser(DEMO_USERNAME, DEMO_PASSWORD.toCharArray(), UserRole.ADMIN);
        return true;
    }

    @Override
    public List<User> listUsers() {
        return users.findAll();
    }

    @Override
    public User addUser(String username, char[] password, UserRole role) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw new ValidationException("Username must be 3 to 30 letters, digits, dots, dashes or underscores");
        }
        checkPassword(password);
        if (users.findByUsername(name).isPresent()) {
            throw new ValidationException("The username '" + name + "' is already taken");
        }
        User added = users.insert(new User(0, name, role, true), hasher.hash(password));
        logger.info("User '" + name + "' added as " + role.getLabel());
        return added;
    }

    @Override
    public User changeRole(int userId, UserRole role) {
        User user = find(userId);
        User changed = new User(user.id(), user.username(), role, user.active());
        checkAnAdminIsLeft(user, changed);
        users.update(changed);
        logger.info("User '" + user.username() + "' is now " + role.getLabel());
        return changed;
    }

    @Override
    public User setActive(int userId, boolean active) {
        User user = find(userId);
        User changed = new User(user.id(), user.username(), user.role(), active);
        checkAnAdminIsLeft(user, changed);
        users.update(changed);
        logger.info("User '" + user.username() + "' " + (active ? "activated" : "deactivated"));
        return changed;
    }

    @Override
    public void resetPassword(int userId, char[] newPassword) {
        User user = find(userId);
        checkPassword(newPassword);
        users.updatePasswordHash(userId, hasher.hash(newPassword));
        logger.info("Password reset for user '" + user.username() + "'");
    }

    private User find(int userId) {
        return users.findById(userId).orElseThrow(() -> new ValidationException("That user no longer exists"));
    }

    private static void checkPassword(char[] password) {
        if (password.length < MIN_PASSWORD || password.length > MAX_PASSWORD) {
            throw new ValidationException("Password must be between " + MIN_PASSWORD + " and " + MAX_PASSWORD
                    + " characters");
        }
    }

    /** Without an active Admin nobody could manage users again, so the last one is protected. */
    private void checkAnAdminIsLeft(User before, User after) {
        if (isActiveAdmin(before) && !isActiveAdmin(after) && users.countActiveAdmins() == 1) {
            throw new ValidationException("'" + before.username()
                    + "' is the last active Admin and must stay an active Admin");
        }
    }

    private static boolean isActiveAdmin(User user) {
        return user.role() == UserRole.ADMIN && user.active();
    }
}
