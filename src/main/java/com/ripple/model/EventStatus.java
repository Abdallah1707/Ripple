package com.ripple.model;

import java.util.Locale;

/** Persisted stage of an event. */
public enum EventStatus {
    PLANNED, OPEN, ONGOING, COMPLETED, CANCELLED;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
    }
}
