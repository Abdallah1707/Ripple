package com.ripple.facade;

import com.ripple.TestDatabase;
import com.ripple.TestFactories;
import com.ripple.factory.DonationRequest;
import com.ripple.model.Attendee;
import com.ripple.model.Beneficiary;
import com.ripple.model.ContactChannel;
import com.ripple.model.DonationMethod;
import com.ripple.model.DonationType;
import com.ripple.model.Distribution;
import com.ripple.model.Donor;
import com.ripple.model.Event;
import com.ripple.model.EventStatus;
import com.ripple.model.Volunteer;
import com.ripple.model.VolunteerHours;
import com.ripple.repository.BeneficiaryRepository;
import com.ripple.repository.Database;
import com.ripple.repository.DistributionRepository;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.DonationTypeRepository;
import com.ripple.repository.DonorRepository;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests that the facade collects the right figures for one year from the repositories. */
class ImpactReportFacadeTest {

    private static final double DELTA = 0.0001;

    @TempDir
    Path tempDir;

    private Database db;
    private DonationRepository donations;
    private EventRepository events;
    private DistributionRepository distributions;
    private VolunteerHoursRepository hours;
    private DonorRepository donors;
    private DonationTypeRepository types;
    private BeneficiaryRepository beneficiaries;
    private VolunteerRepository volunteers;
    private ImpactReportFacade facade;
    private Donor donor;

    @BeforeEach
    void setUp() {
        db = TestDatabase.create(tempDir);
        donors = new DonorRepository(db);
        types = new DonationTypeRepository(db);
        donations = new DonationRepository(db, TestFactories.all());
        events = new EventRepository(db);
        beneficiaries = new BeneficiaryRepository(db);
        distributions = new DistributionRepository(db);
        volunteers = new VolunteerRepository(db);
        hours = new VolunteerHoursRepository(db);
        facade = new ImpactReportFacade(donations, events, distributions, hours);
        donor = donors.insert(new Donor(0, "Mona Ali", "mona@example.com", "", ContactChannel.EMAIL));
    }

    private DonationType type(String name) {
        return types.findAll().stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
    }

    private void cash(String typeName, double amount, LocalDateTime when) {
        donations.insert(TestFactories.create(DonationMethod.CASH, donor, type(typeName),
                new DonationRequest(amount, null, null, 0, 0, when)));
    }

    private void inKind(String typeName, double value, LocalDateTime when) {
        donations.insert(TestFactories.create(DonationMethod.IN_KIND, donor, type(typeName),
                new DonationRequest(0, null, "Blankets", 5, value, when)));
    }

    private void event(String name, LocalDate date) {
        events.insert(new Event(0, name, new EventCategoryRepository(db).findAll().get(0), date, "Cairo", ""));
    }

    /** Opens an event, registers people, marks some as attended and leaves it Ongoing or Completed. */
    private void eventWithAttendees(LocalDate date, int registered, int attended, boolean complete) {
        EventService service = new EventService(events);
        int id = events.insert(new Event(0, "Event", new EventCategoryRepository(db).findAll().get(0), date,
                "Cairo", "")).getId();
        service.changeStage(id, EventStatus.OPEN);
        for (int i = 0; i < registered; i++) {
            service.registerAttendee(new Attendee(0, id, "Person " + i, "", ""));
        }
        service.changeStage(id, EventStatus.ONGOING);
        events.findAttendees(id).stream().limit(attended)
                .forEach(person -> service.markAttendance(id, person.getId(), true));
        if (complete) {
            service.changeStage(id, EventStatus.COMPLETED);
        }
    }

    private Beneficiary beneficiary(String name) {
        return beneficiaries.insert(new Beneficiary(0, name, "", "", "", ""));
    }

    private void distribute(Beneficiary beneficiary, double value, LocalDate date) {
        distributions.insert(new Distribution(0, beneficiary.getId(), "Food box", 1, value, date, ""));
    }

    private Volunteer volunteer() {
        return volunteers.insert(new Volunteer(0, "Omar Samy", "", "", "", ""));
    }

    private void work(Volunteer volunteer, double amount, LocalDate date) {
        hours.insert(new VolunteerHours(0, volunteer.getId(), null, date, amount, ""));
    }

    @Test
    void aYearWithKnownDataGivesTheRightNumbers() {
        cash("General Fund", 100.0, LocalDateTime.of(2026, 3, 5, 10, 0));
        cash("Zakat", 50.0, LocalDateTime.of(2026, 12, 31, 23, 59));
        inKind("Food Supplies", 25.0, LocalDateTime.of(2026, 1, 1, 0, 0));

        event("Winter drive", LocalDate.of(2026, 1, 1));
        event("Iftar", LocalDate.of(2026, 12, 31));

        Beneficiary hoda = beneficiary("Hoda Mahmoud");
        Beneficiary sara = beneficiary("Sara Adel");
        distribute(hoda, 40.0, LocalDate.of(2026, 2, 1));
        distribute(hoda, 60.0, LocalDate.of(2026, 6, 1));
        distribute(sara, 30.0, LocalDate.of(2026, 7, 1));

        Volunteer omar = volunteer();
        work(omar, 3.5, LocalDate.of(2026, 4, 1));
        work(omar, 2.0, LocalDate.of(2026, 5, 1));

        ImpactReport report = facade.buildReport(2026);

        assertEquals(2026, report.year());
        assertEquals(3, report.donationCount());
        assertEquals(175.0, report.donationTotal(), DELTA);
        assertEquals(2, report.eventCount());
        assertEquals(3, report.distributionCount());
        assertEquals(130.0, report.distributionValue(), DELTA);
        assertEquals(2, report.beneficiariesHelped());
        assertEquals(5.5, report.volunteerHours(), DELTA);
    }

    @Test
    void donationValueIsSplitByType() {
        cash("General Fund", 100.0, LocalDateTime.of(2026, 3, 5, 10, 0));
        cash("General Fund", 20.0, LocalDateTime.of(2026, 4, 5, 10, 0));
        cash("Zakat", 50.0, LocalDateTime.of(2026, 5, 5, 10, 0));
        inKind("Food Supplies", 25.0, LocalDateTime.of(2026, 6, 5, 10, 0));

        Map<String, Double> byType = facade.buildReport(2026).donationValueByType();

        assertEquals(120.0, byType.get("General Fund"), DELTA);
        assertEquals(50.0, byType.get("Zakat"), DELTA);
        assertEquals(25.0, byType.get("Food Supplies"), DELTA);
        assertEquals(0.0, byType.get("Education"), DELTA);
        assertEquals(List.of("Education", "Food Supplies", "General Fund", "Zakat"),
                List.copyOf(byType.keySet()));
    }

    @Test
    void dataFromOtherYearsIsNotCounted() {
        cash("General Fund", 100.0, LocalDateTime.of(2026, 3, 5, 10, 0));
        cash("General Fund", 1000.0, LocalDateTime.of(2025, 12, 31, 23, 59));
        cash("General Fund", 2000.0, LocalDateTime.of(2027, 1, 1, 0, 0));
        event("This year", LocalDate.of(2026, 6, 1));
        event("Last year", LocalDate.of(2025, 6, 1));
        event("Next year", LocalDate.of(2027, 1, 1));
        Beneficiary hoda = beneficiary("Hoda Mahmoud");
        Beneficiary sara = beneficiary("Sara Adel");
        distribute(hoda, 10.0, LocalDate.of(2026, 6, 1));
        distribute(sara, 500.0, LocalDate.of(2025, 6, 1));
        Volunteer omar = volunteer();
        work(omar, 4.0, LocalDate.of(2026, 6, 1));
        work(omar, 10.0, LocalDate.of(2025, 6, 1));

        ImpactReport report = facade.buildReport(2026);

        assertEquals(1, report.donationCount());
        assertEquals(100.0, report.donationTotal(), DELTA);
        assertEquals(100.0, report.donationValueByType().get("General Fund"), DELTA);
        assertEquals(1, report.eventCount());
        assertEquals(1, report.distributionCount());
        assertEquals(10.0, report.distributionValue(), DELTA);
        assertEquals(1, report.beneficiariesHelped());
        assertEquals(4.0, report.volunteerHours(), DELTA);
    }

    @Test
    void attendanceRateCoversAllCompletedEventsOfTheYear() {
        eventWithAttendees(LocalDate.of(2026, 1, 1), 3, 3, true);
        eventWithAttendees(LocalDate.of(2026, 12, 31), 5, 1, true);
        eventWithAttendees(LocalDate.of(2026, 6, 1), 10, 0, false); // still Ongoing, so not counted
        eventWithAttendees(LocalDate.of(2025, 12, 31), 4, 4, true); // another year
        event("Planned", LocalDate.of(2026, 7, 1));

        ImpactReport report = facade.buildReport(2026);

        assertEquals(4, report.eventCount());
        assertEquals(2, report.completedEventCount());
        assertEquals(8, report.registeredCount());
        assertEquals(4, report.attendedCount());
        assertEquals(50.0, report.attendanceRate(), DELTA); // 4 of 8 people, not the average of 100% and 20%
    }

    @Test
    void attendanceRateIsZeroWhenNobodyRegistered() {
        eventWithAttendees(LocalDate.of(2026, 3, 1), 0, 0, true);

        ImpactReport report = facade.buildReport(2026);

        assertEquals(1, report.completedEventCount());
        assertEquals(0.0, report.attendanceRate(), DELTA);
    }

    @Test
    void anEmptyYearGivesZeros() {
        cash("General Fund", 100.0, LocalDateTime.of(2026, 3, 5, 10, 0));

        ImpactReport report = facade.buildReport(2030);

        assertEquals(0, report.donationCount());
        assertEquals(0.0, report.donationTotal(), DELTA);
        assertEquals(0, report.eventCount());
        assertEquals(0, report.completedEventCount());
        assertEquals(0.0, report.attendanceRate(), DELTA);
        assertEquals(0, report.distributionCount());
        assertEquals(0.0, report.distributionValue(), DELTA);
        assertEquals(0, report.beneficiariesHelped());
        assertEquals(0.0, report.volunteerHours(), DELTA);
        report.donationValueByType().values().forEach(value -> assertEquals(0.0, value, DELTA));
    }

    @Test
    void buildingAgainShowsNewData() {
        assertEquals(0, facade.buildReport(2026).donationCount());
        assertEquals(0, facade.buildReport(2026).distributionCount());

        cash("Zakat", 80.0, LocalDateTime.of(2026, 3, 5, 10, 0));
        distribute(beneficiary("Hoda Mahmoud"), 40.0, LocalDate.of(2026, 3, 6));
        ImpactReport again = facade.buildReport(2026);

        assertEquals(1, again.donationCount());
        assertEquals(80.0, again.donationTotal(), DELTA);
        assertEquals(1, again.distributionCount());
        assertEquals(1, again.beneficiariesHelped());
    }

    @Test
    void theTypeFiguresCannotBeChangedFromOutside() {
        ImpactReport report = facade.buildReport(2026);

        assertThrows(UnsupportedOperationException.class,
                () -> report.donationValueByType().put("Zakat", 1.0));
    }
}
