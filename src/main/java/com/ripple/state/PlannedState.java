package com.ripple.state;

import com.ripple.model.EventStatus;
import java.util.Set;

/** State pattern concrete state for Planned events. */
public final class PlannedState implements EventState {
    @Override
    public EventStatus status() {
        return EventStatus.PLANNED;
    }

    @Override
    public Set<EventStatus> nextStages() {
        return Set.of(EventStatus.OPEN, EventStatus.CANCELLED);
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public boolean canAssignVolunteers() {
        return true;
    }
}
