package com.ripple.model;

import java.time.LocalDate;

/**
 * One entry of volunteer work: who, how many hours, on which day, and optionally at which event.
 * {@code eventId} is {@code null} for general work that isn't tied to an event.
 */
public record VolunteerHours(int id, int volunteerId, Integer eventId, LocalDate workDate, double hours,
                             String notes) {
}