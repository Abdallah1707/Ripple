package com.ripple.state;

import com.ripple.model.EventStatus;
import java.util.Set;

/** State pattern interface. Stages grant only the operations they support. */
public interface EventState {
    EventStatus status();

    default Set<EventStatus> nextStages() {
        return Set.of();
    }

    default boolean canEdit() {
        return false;
    }

    default boolean canRegister() {
        return false;
    }

    default boolean canMarkAttendance() {
        return false;
    }
}
