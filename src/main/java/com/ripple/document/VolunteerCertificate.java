package com.ripple.document;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import com.ripple.model.Volunteer;

/** Template Method pattern, Concrete Class: a volunteer's certificate. */
public class VolunteerCertificate extends OrganizationDocument {

    private final Volunteer volunteer;
    private final double totalHours;
    private final List<String> eventNames;
    private final LocalDate issuedOn;

    /** Creates a certificate from the calculated hours and event names. */
    public VolunteerCertificate(Volunteer volunteer, double totalHours, List<String> eventNames,
                                LocalDate issuedOn) {
        this.volunteer = volunteer;
        this.totalHours = totalHours;
        this.eventNames = List.copyOf(eventNames);
        this.issuedOn = issuedOn;
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public double getTotalHours() {
        return totalHours;
    }

    public List<String> getEventNames() {
        return eventNames;
    }

    @Override
    protected String title() {
        return "Certificate of Volunteer Service";
    }

    @Override
    protected String recipient() {
        return "Awarded to: " + volunteer.getName();
    }

    @Override
    protected String body() {
        String events = eventNames.isEmpty() ? "general volunteering"
                : String.join(", ", eventNames);
        return "In recognition of generous time given to our organization." + System.lineSeparator()
                + "Events helped at: " + events;
    }

    @Override
    protected String summary() {
        return "Total volunteer hours: " + formatHours(totalHours);
    }

    /** The hook: a signature line and the date. */
    @Override
    protected String footer() {
        return "Signed: ______________________   Date: " + issuedOn;
    }

    /** Shows 8.0 as 8. */
    static String formatHours(double hours) {
        return hours == Math.rint(hours) ? String.format(Locale.US, "%.0f", hours)
                : String.format(Locale.US, "%.2f", hours).replaceAll("0+$", "");
    }
}