package com.ripple.state;

import com.ripple.model.EventStatus;

/** State pattern concrete state for Completed events. */
public final class CompletedState implements EventState {
    @Override
    public EventStatus status() {
        return EventStatus.COMPLETED;
    }
}
