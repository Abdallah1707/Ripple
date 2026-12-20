package com.ripple.service;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.ripple.TestDatabase;
import com.ripple.document.VolunteerCertificate;
import com.ripple.model.Event;
import com.ripple.model.Volunteer;
import com.ripple.model.VolunteerHours;
import com.ripple.repository.Database;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;

/** Tests for VolunteerService and VolunteerHoursRepository. */
class VolunteerServiceTest {

    @TempDir
    Path tempDir;

    private VolunteerService service;
    private VolunteerRepository volunteers;
    private EventRepository events;
    private int volunteerId;
    private int eventId;

    @BeforeEach
    void setUp() {
        Database db = TestDatabase.create(tempDir);
        volunteers = new VolunteerRepository(db);
        events = new EventRepository(db);
        service = new VolunteerService(volunteers, new VolunteerHoursRepository(db), events);
        volunteerId = volunteers.insert(new Volunteer(0, "Sara Hassan", "", "", "", "")).getId();
        var category = new EventCategoryRepository(db).findAll().get(0);
        eventId = events.insert(new Event(0, "Food drive", category, LocalDate.now().plusDays(5), "Cairo", ""))
                .getId();
    }

    @Test
    void hoursAreSavedAndTotalled() {
        service.logHours(volunteerId, eventId, 3, LocalDate.now(), "packing");
        service.logHours(volunteerId, null, 5, LocalDate.now().minusDays(1), "");

        assertEquals(2, service.listHours(volunteerId).size());
        assertEquals(8, service.totalHours(volunteerId), 0.001);
        VolunteerHours withEvent = service.listHours(volunteerId).stream()
                .filter(h -> h.eventId() != null).findFirst().orElseThrow();
        assertEquals(eventId, withEvent.eventId());
    }

    @Test
    void hoursMustBeAboveZeroAndAtMost24() {
        assertThrows(ValidationException.class, () -> service.logHours(volunteerId, null, 0, LocalDate.now(), ""));
        assertThrows(ValidationException.class, () -> service.logHours(volunteerId, null, -2, LocalDate.now(), ""));
        assertThrows(ValidationException.class, () -> service.logHours(volunteerId, null, 24.5, LocalDate.now(), ""));
        assertThrows(ValidationException.class,
                () -> service.logHours(volunteerId, null, Double.NaN, LocalDate.now(), ""));
        service.logHours(volunteerId, null, 24, LocalDate.now(), ""); // exactly 24 is fine

        assertEquals(1, service.listHours(volunteerId).size());
    }

    @Test
    void theDateCantBeInTheFuture() {
        assertThrows(ValidationException.class,
                () -> service.logHours(volunteerId, null, 2, LocalDate.now().plusDays(1), ""));
        assertTrue(service.listHours(volunteerId).isEmpty());
    }

    @Test
    void theVolunteerAndEventMustExist() {
        assertThrows(ValidationException.class, () -> service.logHours(999, null, 2, LocalDate.now(), ""));
        assertThrows(ValidationException.class, () -> service.logHours(volunteerId, 999, 2, LocalDate.now(), ""));
    }

    @Test
    void theCertificateTotalMatchesTheLoggedHours() {
        service.logHours(volunteerId, eventId, 3, LocalDate.now(), "");
        service.logHours(volunteerId, eventId, 5, LocalDate.now(), "");

        VolunteerCertificate certificate = service.buildCertificate(volunteerId);

        assertEquals(8, certificate.getTotalHours(), 0.001);
        assertEquals(java.util.List.of("Food drive"), certificate.getEventNames()); // each event once
        assertTrue(certificate.render().contains("Total volunteer hours: 8"));
    }

    @Test
    void noCertificateForAVolunteerWithZeroHours() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.buildCertificate(volunteerId));

        assertTrue(e.getMessage().contains("no logged hours"), e.getMessage());
    }

    @Test
    void deletingAVolunteerDeletesTheirHoursAndDeletingAnEventKeepsThem() {
        service.logHours(volunteerId, eventId, 4, LocalDate.now(), "");

        events.delete(eventId);
        assertEquals(1, service.listHours(volunteerId).size()); // hours kept
        assertEquals(null, service.listHours(volunteerId).get(0).eventId()); // event cleared

        volunteers.delete(volunteerId);
        assertTrue(service.listHours(volunteerId).isEmpty());
    }
}