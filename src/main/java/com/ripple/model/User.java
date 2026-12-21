package com.ripple.model;

/**
 * A person who can log in to Ripple.
 * The password hash is left out on purpose: only the repository and the login code need it,
 * so a screen or a log line can never show it by mistake.
 *
 * @param id       the database id, 0 before it's saved
 * @param username the login name, unique ignoring case
 * @param role     Admin or Staff
 * @param active   false for a deactivated user, who can't log in
 */
public record User(int id, String username, UserRole role, boolean active) {
}
