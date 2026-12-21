package com.ripple.model;

import java.time.LocalDate;

/** Hours a volunteer worked on one day. eventId is null if there was no event. */
public record VolunteerHours(int id, int volunteerId, Integer eventId, LocalDate workDate, double hours,
                             String notes) {
}