package com.ripple.state;

import com.ripple.model.EventStatus;
import com.ripple.service.ValidationException;

import java.util.Map;

/** State pattern context. Holds the current stage and asks it what is allowed. */
public final class EventLifecycle {
    private static final Map<EventStatus, EventState> STAGES = Map.of(
            EventStatus.PLANNED, new PlannedState(),
            EventStatus.OPEN, new OpenState(),
            EventStatus.ONGOING, new OngoingState(),
            EventStatus.COMPLETED, new CompletedState(),
            EventStatus.CANCELLED, new CancelledState());

    private EventState current;

    public EventLifecycle(EventStatus status) {
        current = STAGES.get(status);
    }

    public EventState current() {
        return current;
    }

    public void transitionTo(EventStatus target) {
        if (target == null || !current.nextStages().contains(target)) {
            throw new ValidationException("Cannot move an event from " + current.status() + " to " + target);
        }
        current = STAGES.get(target);
    }

    public void requireRegistration() {
        if (!current.canRegister()) {
            throw new ValidationException("Registration requires an Open event. Current stage is " + current.status());
        }
    }

    public void requireAttendance() {
        if (!current.canMarkAttendance()) {
            throw new ValidationException("Attendance requires an Ongoing event. Current stage is " + current.status());
        }
    }

    public void requireVolunteerAssignment() {
        if (!current.canAssignVolunteers()) {
            throw new ValidationException("Cannot assign volunteers to an event in the " + current.status() + " stage");
        }
    }

    public void requireEdit() {
        if (!current.canEdit()) {
            throw new ValidationException("Cannot edit or delete an event in the " + current.status() + " stage");
        }
    }
}
