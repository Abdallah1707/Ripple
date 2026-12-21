package com.ripple.model;

/** A person who can log in. The password hash is left out so it's never shown by mistake. */
public record User(int id, String username, UserRole role, boolean active) {
}
