package com.ripple.service;

import com.ripple.communication.CommunicationService;
import com.ripple.communication.CommunicationStrategy;
import com.ripple.communication.DeliveryResult;
import com.ripple.model.Attendee;
import com.ripple.model.Event;
import com.ripple.model.EventStatus;
import com.ripple.repository.EventRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * Sends a reminder about an event to all its attendees on one channel.
 * It has its own {@link CommunicationService}, so it never changes the channel chosen on the
 * Communication screen. Past, Completed and Cancelled events
 * and events with no attendees are refused.
 */
public class ReminderService {

    private final EventRepository eventRepository;
    private final CommunicationService communicationService;
    private final Supplier<LocalDate> today;

    /** Creates the service. */
    public ReminderService(EventRepository eventRepository, CommunicationService communicationService) {
        this(eventRepository, communicationService, LocalDate::now);
    }

    /** Creates the service with a fixed "today", for tests. */
    public ReminderService(EventRepository eventRepository, CommunicationService communicationService,
                           Supplier<LocalDate> today) {
        this.eventRepository = eventRepository;
        this.communicationService = communicationService;
        this.today = today;
    }

    /**
     * Reminds every attendee of the event. Throws {@link ValidationException} if the event is
     * missing, Completed, Cancelled, already over or has no attendees, and nothing is sent.
     */
    public List<DeliveryResult> sendReminder(Integer eventId, CommunicationStrategy strategy) {
        if (strategy == null) {
            throw new ValidationException("Choose a channel for the reminder");
        }
        Event event = (eventId == null ? null : eventRepository.findById(eventId).orElse(null));
        if (event == null) {
            throw new ValidationException("Choose an event to send a reminder for");
        }
        if (event.getStatus() == EventStatus.COMPLETED || event.getStatus() == EventStatus.CANCELLED) {
            throw new ValidationException("'" + event.getName() + "' is " + event.getStatus()
                    + ", so no reminder was sent");
        }
        if (event.getEventDate().isBefore(today.get())) {
            throw new ValidationException("'" + event.getName() + "' is already over, so no reminder was sent");
        }
        List<Attendee> attendees = eventRepository.findAttendees(event.getId());
        if (attendees.isEmpty()) {
            throw new ValidationException("'" + event.getName() + "' has no attendees to remind");
        }
        communicationService.setStrategy(strategy);
        return communicationService.sendToAll(attendees, subjectFor(event), bodyFor(event));
    }

    /** The reminder subject. */
    static String subjectFor(Event event) {
        return "Reminder: " + event.getName();
    }

    /** The reminder text: name, date and location. Kept short so it fits in one SMS. */
    static String bodyFor(Event event) {
        String where = event.getLocation().isBlank() ? "" : " at " + event.getLocation();
        return "Reminder: " + event.getName() + " is on " + event.getEventDate() + where
                + ". See you there! - Ripple";
    }
}
