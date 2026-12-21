package com.ripple.state;

import com.ripple.model.EventStatus;
import java.util.Set;

/** State pattern concrete state for Ongoing events. */
public final class OngoingState implements EventState {
    @Override
    public EventStatus status() {
        return EventStatus.ONGOING;
    }

    @Override
    public Set<EventStatus> nextStages() {
        return Set.of(EventStatus.COMPLETED);
    }

    @Override
    public boolean canMarkAttendance() {
        return true;
    }

    @Override
    public boolean canAssignVolunteers() {
        return true;
    }
}
