package com.ripple.model;

/** What a user is allowed to do. Only an Admin can manage users and build reports. */
public enum UserRole {
    ADMIN("Admin"),
    STAFF("Staff");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    /** The name shown on the screen, like "Admin". */
    public String getLabel() {
        return label;
    }

    /** Shows the label in combo boxes. */
    @Override
    public String toString() {
        return label;
    }
}
