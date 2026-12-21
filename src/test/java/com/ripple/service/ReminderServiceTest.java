package com.ripple.service;

import com.ripple.TestDatabase;
import com.ripple.communication.CommunicationService;
import com.ripple.communication.DeliveryResult;
import com.ripple.communication.EmailStrategy;
import com.ripple.communication.MessageLogEntry;
import com.ripple.communication.SmsStrategy;
import com.ripple.communication.WhatsAppAdapter;
import com.ripple.communication.WhatsAppGateway;
import com.ripple.model.Attendee;
import com.ripple.model.ContactChannel;
import com.ripple.model.Event;
import com.ripple.model.EventStatus;
import com.ripple.repository.Database;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.MessageLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the event reminder rules and what the attendees receive. */
class ReminderServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    @TempDir
    Path tempDir;

    private EventRepository events;
    private MessageLogRepository log;
    private CommunicationService reminderSender;
    private ReminderService service;
    private Database db;

    @BeforeEach
    void setUp() {
        db = TestDatabase.create(tempDir);
        events = new EventRepository(db);
        log = new MessageLogRepository(db);
        reminderSender = new CommunicationService(log);
        service = new ReminderService(events, reminderSender, () -> TODAY);
    }

    private Event event(String name, LocalDate date, String location) {
        Event saved = events.insert(new Event(0, name, new EventCategoryRepository(db).findAll().get(0), date, location, ""));
        new EventService(events).changeStage(saved.getId(), EventStatus.OPEN);
        return events.findById(saved.getId()).orElseThrow();
    }

    @Test
    void everyAttendeeOfAFutureEventIsReminded() {
        Event event = event("Winter drive", TODAY.plusDays(5), "Cairo");
        events.addAttendee(new Attendee(0, event.getId(), "Laila", "laila@example.com", "01012345678"));
        events.addAttendee(new Attendee(0, event.getId(), "Karim", "", "01198765432"));

        List<DeliveryResult> results = service.sendReminder(event.getId(), new WhatsAppAdapter(new WhatsAppGateway()));

        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(DeliveryResult::success));
        List<MessageLogEntry> entries = log.findAll();
        assertTrue(entries.stream().allMatch(e -> e.channel() == ContactChannel.WHATSAPP));
        assertEquals("Reminder: Winter drive is on " + TODAY.plusDays(5) + " at Cairo. See you there! - Ripple",
                entries.get(0).body());
    }

    @Test
    void anEventTodayCanStillBeRemindedButAPastOneCant() {
        Event today = event("Bake sale", TODAY, "");
        events.addAttendee(new Attendee(0, today.getId(), "Laila", "laila@example.com", ""));
        Event past = event("Old drive", TODAY.minusDays(1), "Giza");
        events.addAttendee(new Attendee(0, past.getId(), "Laila", "laila@example.com", ""));

        assertTrue(service.sendReminder(today.getId(), new EmailStrategy()).get(0).success());
        assertEquals("Reminder: Bake sale is on " + TODAY + ". See you there! - Ripple", log.findAll().get(0).body());

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.sendReminder(past.getId(), new EmailStrategy()));
        assertEquals("'Old drive' is already over, so no reminder was sent", error.getMessage());
        assertEquals(1, log.findAll().size());
    }

    @Test
    void completedAndCancelledEventsAreRefusedEvenIfTheDateIsStillAhead() {
        EventService stages = new EventService(events);
        Event completed = event("Finished early", TODAY.plusDays(3), "Cairo");
        events.addAttendee(new Attendee(0, completed.getId(), "Laila", "laila@example.com", ""));
        stages.changeStage(completed.getId(), EventStatus.ONGOING);
        assertTrue(service.sendReminder(completed.getId(), new EmailStrategy()).get(0).success()); // Ongoing is fine
        stages.changeStage(completed.getId(), EventStatus.COMPLETED);
        Event cancelled = event("Called off", TODAY.plusDays(3), "Cairo");
        events.addAttendee(new Attendee(0, cancelled.getId(), "Laila", "laila@example.com", ""));
        stages.changeStage(cancelled.getId(), EventStatus.CANCELLED);

        assertEquals("'Finished early' is Completed, so no reminder was sent",
                assertThrows(ValidationException.class,
                        () -> service.sendReminder(completed.getId(), new EmailStrategy())).getMessage());
        assertEquals("'Called off' is Cancelled, so no reminder was sent",
                assertThrows(ValidationException.class,
                        () -> service.sendReminder(cancelled.getId(), new EmailStrategy())).getMessage());
        assertEquals(1, log.findAll().size()); // only the reminder sent while it was Ongoing
    }

    @Test
    void anEventWithNoAttendeesIsRefused() {
        Event event = event("Workshop", TODAY.plusDays(1), "Alex");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.sendReminder(event.getId(), new EmailStrategy()));
        assertEquals("'Workshop' has no attendees to remind", error.getMessage());
        assertTrue(log.findAll().isEmpty());
    }

    @Test
    void aMissingEventOrChannelIsRefused() {
        assertThrows(ValidationException.class, () -> service.sendReminder(null, new EmailStrategy()));
        assertThrows(ValidationException.class, () -> service.sendReminder(999, new EmailStrategy()));
        Event event = event("Workshop", TODAY.plusDays(1), "Alex");
        assertThrows(ValidationException.class, () -> service.sendReminder(event.getId(), null));
    }

    @Test
    void attendeesWithoutAnAddressOnTheChannelAreSkippedAndLogged() {
        Event event = event("Winter drive", TODAY.plusDays(2), "Cairo");
        events.addAttendee(new Attendee(0, event.getId(), "Laila", "laila@example.com", ""));

        List<DeliveryResult> results = service.sendReminder(event.getId(), new SmsStrategy());

        assertFalse(results.get(0).success());
        assertEquals("FAILED: no valid phone number", log.findAll().get(0).status());
    }

    @Test
    void theReminderUsesItsOwnCommunicationService() {
        CommunicationService screenSender = new CommunicationService(log);
        EmailStrategy chosenOnScreen = new EmailStrategy();
        screenSender.setStrategy(chosenOnScreen);
        Event event = event("Winter drive", TODAY.plusDays(2), "Cairo");
        events.addAttendee(new Attendee(0, event.getId(), "Karim", "", "01198765432"));

        service.sendReminder(event.getId(), new SmsStrategy());

        assertSame(chosenOnScreen, screenSender.getStrategy());
        assertEquals(ContactChannel.SMS, reminderSender.getStrategy().getChannel());
    }
}
