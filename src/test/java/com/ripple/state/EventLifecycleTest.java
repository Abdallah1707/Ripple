package com.ripple.state;

import com.ripple.model.EventStatus;
import com.ripple.service.ValidationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;
import java.util.Set;

import static com.ripple.model.EventStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/** Checks the full State pattern transition and action matrix. */
class EventLifecycleTest {
    private static final Map<EventStatus, Set<EventStatus>> ALLOWED = Map.of(
            PLANNED, Set.of(OPEN, CANCELLED), OPEN, Set.of(ONGOING, CANCELLED),
            ONGOING, Set.of(COMPLETED), COMPLETED, Set.of(), CANCELLED, Set.of());

    @ParameterizedTest
    @EnumSource(EventStatus.class)
    void checksEveryDestination(EventStatus from) {
        for (EventStatus to : EventStatus.values()) {
            EventLifecycle lifecycle = new EventLifecycle(from);
            if (ALLOWED.get(from).contains(to)) {
                lifecycle.transitionTo(to);
                assertEquals(to, lifecycle.current().status());
            } else {
                assertThrows(ValidationException.class, () -> lifecycle.transitionTo(to));
                assertEquals(from, lifecycle.current().status());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(EventStatus.class)
    void checksEveryAction(EventStatus status) {
        EventLifecycle lifecycle = new EventLifecycle(status);
        check(status == OPEN, lifecycle::requireRegistration);
        check(status == ONGOING, lifecycle::requireAttendance);
        check(status == PLANNED || status == OPEN, lifecycle::requireEdit);
        check(status == PLANNED || status == OPEN || status == ONGOING, lifecycle::requireVolunteerAssignment);
    }

    private void check(boolean allowed, Runnable action) {
        if (allowed) {
            assertDoesNotThrow(action::run);
        } else {
            assertThrows(ValidationException.class, action::run);
        }
    }
}
