package com.ripple.service;

import java.time.LocalDate;
import java.util.List;

import com.ripple.document.VolunteerCertificate;
import com.ripple.model.Volunteer;
import com.ripple.model.VolunteerHours;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;

/**
 * Business rules for volunteer hours and certificates.
 */
public class VolunteerService {

    /** Most hours one entry can have. */
    public static final double MAX_HOURS_PER_ENTRY = 24;

    private final VolunteerRepository volunteers;
    private final VolunteerHoursRepository hours;
    private final EventRepository events;

    /** Creates the service. */
    public VolunteerService(VolunteerRepository volunteers, VolunteerHoursRepository hours,
                            EventRepository events) {
        this.volunteers = volunteers;
        this.hours = hours;
        this.events = events;
    }

    /**
     * Checks and saves one entry of hours. The event is optional (null).
     * Throws {@link ValidationException} if a rule is broken, and saves nothing.
     */
    public VolunteerHours logHours(int volunteerId, Integer eventId, double amount, LocalDate date, String notes) {
        if (volunteers.findById(volunteerId).isEmpty()) {
            throw new ValidationException("Choose an existing volunteer");
        }
        if (eventId != null && events.findById(eventId).isEmpty()) {
            throw new ValidationException("That event no longer exists");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new ValidationException("Hours must be above 0");
        }
        if (amount > MAX_HOURS_PER_ENTRY) {
            throw new ValidationException("Hours can't be more than 24 in one entry");
        }
        if (date == null || date.isAfter(LocalDate.now())) {
            throw new ValidationException("Enter a date of today or earlier");
        }
        String cleanNotes = notes == null ? "" : notes.trim();
        return hours.insert(new VolunteerHours(0, volunteerId, eventId, date, amount, cleanNotes));
    }

    /** The hours of one volunteer, newest first. */
    public List<VolunteerHours> listHours(int volunteerId) {
        return hours.findByVolunteer(volunteerId);
    }

    /** Total logged hours of one volunteer. */
    public double totalHours(int volunteerId) {
        return hours.totalHours(volunteerId);
    }

    /** Builds the certificate. A volunteer with no hours gets a {@link ValidationException}. */
    public VolunteerCertificate buildCertificate(int volunteerId) {
        Volunteer volunteer = volunteers.findById(volunteerId)
                .orElseThrow(() -> new ValidationException("Choose an existing volunteer"));
        double total = hours.totalHours(volunteerId);
        if (total <= 0) {
            throw new ValidationException(volunteer.getName()
                    + " has no logged hours yet, so there is no certificate");
        }
        return new VolunteerCertificate(volunteer, total, hours.findEventNames(volunteerId), LocalDate.now());
    }
}