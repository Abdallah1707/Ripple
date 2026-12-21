package com.ripple.state;

import com.ripple.model.EventStatus;

/** State pattern concrete state for Cancelled events. */
public final class CancelledState implements EventState {
    @Override
    public EventStatus status() {
        return EventStatus.CANCELLED;
    }
}
