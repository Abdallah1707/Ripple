package com.ripple.state;

import com.ripple.model.EventStatus;
import java.util.Set;

/** State pattern concrete state for Open events. */
public final class OpenState implements EventState {
    @Override
    public EventStatus status() {
        return EventStatus.OPEN;
    }

    @Override
    public Set<EventStatus> nextStages() {
        return Set.of(EventStatus.ONGOING, EventStatus.CANCELLED);
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public boolean canAssignVolunteers() {
        return true;
    }
}
