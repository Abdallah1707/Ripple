package com.ripple.controller;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.ripple.TestDatabase;
import com.ripple.model.Event;
import com.ripple.model.EventStatus;
import com.ripple.model.Volunteer;
import com.ripple.repository.Database;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.EventService;
import com.ripple.service.VolunteerService;

/** Tests for VolunteerController. */
class VolunteerControllerTest {

    @TempDir
    Path tempDir;

    private VolunteerController controller;
    private VolunteerRepository volunteers;
    private EventController events;
    private int eventId;

    @BeforeEach
    void setUp() {
        Database db = TestDatabase.create(tempDir);
        volunteers = new VolunteerRepository(db);
        EventRepository eventRepository = new EventRepository(db);
        controller = new VolunteerController(volunteers,
        new VolunteerService(volunteers, new VolunteerHoursRepository(db), eventRepository));
        events = new EventController(new EventService(eventRepository), eventRepository, volunteers);
        int categoryId = new EventCategoryRepository(db).findAll().get(0).getId();
        assertTrue(events.saveEvent(null, "Food drive", categoryId, "2026-12-15", "Cairo", "").success());
        eventId = events.listEvents().get(0).getId();
    }

    @Test
    void addEditAndDeleteWork() {
        assertTrue(controller.saveVolunteer(null, "Sara Hassan", "sara@example.com", "01012345678",
                "First aid", "Weekends").success());
        Volunteer saved = controller.listVolunteers().get(0);
        assertEquals("First aid", saved.getSkills());

        Result updated = controller.saveVolunteer(saved.getId(), "Sara H.", "", "", "Driving", "Evenings");
        assertTrue(updated.success());
        Volunteer reloaded = controller.listVolunteers().get(0);
        assertEquals("Sara H.", reloaded.getName());
        assertEquals("Driving", reloaded.getSkills());
        assertEquals(1, controller.listVolunteers().size()); // updated, not duplicated

        assertTrue(controller.deleteVolunteer(saved.getId()).success());
        assertTrue(controller.listVolunteers().isEmpty());
    }

    @Test
    void nameIsRequiredAndNothingIsSaved() {
        Result result = controller.saveVolunteer(null, "   ", "", "", "", "");
        assertFalse(result.success());
        assertEquals("Name is required", result.message());
        assertTrue(controller.listVolunteers().isEmpty());
    }

    @Test
    void emailAndPhoneAreCheckedOnlyWhenFilledIn() {
        assertFalse(controller.saveVolunteer(null, "Omar", "not-an-email", "", "", "").success());
        assertFalse(controller.saveVolunteer(null, "Omar", "", "12ab", "", "").success());
        assertTrue(controller.saveVolunteer(null, "Omar", "", "", "", "").success()); // both empty is fine
        assertEquals(1, controller.listVolunteers().size());
    }

    @Test
    void assigningTheSameVolunteerTwiceDoesNotCreateADuplicate() {
        controller.saveVolunteer(null, "Sara Hassan", "", "", "", "");
        int volunteerId = controller.listVolunteers().get(0).getId();

        assertTrue(controller.assignToEvent(volunteerId, eventId).success());
        Result second = controller.assignToEvent(volunteerId, eventId);

        assertFalse(second.success());
        assertEquals(1, events.listVolunteers(eventId).size());
        // still one row even when calling the repository directly
        volunteers.assignToEvent(volunteerId, eventId);
        assertEquals(1, events.listVolunteers(eventId).size());
    }

    @Test
    void assignmentNeedsAVolunteerAndAnEvent() {
        assertFalse(controller.assignToEvent(0, eventId).success());
        assertFalse(controller.assignToEvent(1, 0).success());
    }

    @Test
    void volunteersCanBeAssignedUntilTheEventIsCompleted() {
        assertTrue(assignNewVolunteer("Planned").success());
        events.changeStage(eventId, EventStatus.OPEN);
        assertTrue(assignNewVolunteer("Open").success());
        events.changeStage(eventId, EventStatus.ONGOING);
        assertTrue(assignNewVolunteer("Ongoing").success());
        events.changeStage(eventId, EventStatus.COMPLETED);

        Result refused = assignNewVolunteer("Completed");

        assertFalse(refused.success());
        assertTrue(refused.message().contains("Completed"), refused.message());
        assertEquals(3, events.listVolunteers(eventId).size());
    }

    @Test
    void aCancelledEventTakesNoVolunteers() {
        events.changeStage(eventId, EventStatus.CANCELLED);

        assertFalse(assignNewVolunteer("Sara Hassan").success());
        assertTrue(events.listVolunteers(eventId).isEmpty());
    }

    @Test
    void assigningToAMissingEventOrVolunteerIsRefused() {
        assertEquals("That event no longer exists", assignNewVolunteer("Sara Hassan", 999).message());
        assertEquals("Choose an existing volunteer", controller.assignToEvent(999, eventId).message());
    }

    private Result assignNewVolunteer(String name) {
        return assignNewVolunteer(name, eventId);
    }

    private Result assignNewVolunteer(String name, int event) {
        controller.saveVolunteer(null, name, "", "", "", "");
        int id = controller.listVolunteers().stream()
                .filter(v -> v.getName().equals(name)).findFirst().orElseThrow().getId();
        return controller.assignToEvent(id, event);
    }

    @Test
    void deletingAVolunteerRemovesTheirAssignments() {
        controller.saveVolunteer(null, "Sara Hassan", "", "", "", "");
        int volunteerId = controller.listVolunteers().get(0).getId();
        controller.assignToEvent(volunteerId, eventId);

        controller.deleteVolunteer(volunteerId);

        assertTrue(events.listVolunteers(eventId).isEmpty());
        Event stillThere = events.listEvents().get(0);
        assertEquals("Food drive", stillThere.getName()); // the event is still there
    }
    @Test
    void logHoursAndViewTheCertificate() {
        controller.saveVolunteer(null, "Sara Hassan", "", "", "", "");
        int volunteerId = controller.listVolunteers().get(0).getId();
        String today = java.time.LocalDate.now().toString();

        assertFalse(controller.getCertificate(volunteerId).success()); // no hours yet
        assertTrue(controller.logHours(volunteerId, eventId, "3", today, "").success());
        assertTrue(controller.logHours(volunteerId, 0, "5", today, "").success());

        Result certificate = controller.getCertificate(volunteerId);
        assertTrue(certificate.success());
        assertTrue(certificate.message().contains("Total volunteer hours: 8"), certificate.message());
        assertEquals(8, controller.totalHours(volunteerId), 0.001);
    }

    @Test
    void wrongHoursInputShowsAMessageAndSavesNothing() {
        controller.saveVolunteer(null, "Sara Hassan", "", "", "", "");
        int volunteerId = controller.listVolunteers().get(0).getId();
        String today = java.time.LocalDate.now().toString();

        assertEquals("Hours must be a number", controller.logHours(volunteerId, 0, "abc", today, "").message());
        assertFalse(controller.logHours(volunteerId, 0, "0", today, "").success());
        assertFalse(controller.logHours(volunteerId, 0, "25", today, "").success());
        assertEquals("Enter the date in YYYY-MM-DD format", controller.logHours(volunteerId, 0, "2", "x", "").message());
        assertFalse(controller.logHours(0, 0, "2", today, "").success());
        assertTrue(controller.listHours(volunteerId).isEmpty());
    }
}
