package com.ripple.model;

/** A person registered for an event. */
public class Attendee extends Person {

    private final int eventId;

    private final String ticketNumber;
    private final boolean attended;

    public String getTicketNumber() {
        return ticketNumber == null && getId() > 0
                ? String.format(java.util.Locale.ROOT, "TKT-%04d-%04d", eventId, getId()) : ticketNumber;
    }

    public boolean isAttended() {
        return attended;
    }

    /** Creates an attendee. */
    public Attendee(int id, int eventId, String name, String email, String phone) {
        this(id, eventId, name, email, phone, null, false);
    }

    public Attendee(int id, int eventId, String name, String email, String phone, String ticketNumber,
                    boolean attended) {
        super(id, name, email, phone);
        this.ticketNumber = ticketNumber;
        this.attended = attended;
        this.eventId = eventId;
    }

    public int getEventId() {
        return eventId;
    }
}
