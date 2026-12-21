package com.ripple.controller;

import com.ripple.facade.ImpactReport;
import com.ripple.facade.ImpactReportFacade;
import com.ripple.logging.ApplicationLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that only Admins build reports, that the year is checked, and that the facade is called once. */
class ReportControllerTest {

    /** A facade that counts its calls instead of reading the database. */
    private static class CountingFacade extends ImpactReportFacade {
        private int calls;
        private int lastYear;
        private RuntimeException failure;

        CountingFacade() {
            super(null, null, null, null);
        }

        @Override
        public ImpactReport buildReport(int year) {
            calls++;
            lastYear = year;
            if (failure != null) {
                throw failure;
            }
            return new ImpactReport(year, 0, 0, Map.of(), 0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    private CountingFacade facade;
    private AtomicBoolean admin;
    private ReportController controller;

    @BeforeEach
    void setUp() {
        facade = new CountingFacade();
        admin = new AtomicBoolean(true);
        controller = new ReportController(facade, admin::get);
    }

    @Test
    void anAdminGetsTheReportWithOneCallToTheFacade() {
        ReportOutcome outcome = controller.buildReport("2026");

        assertTrue(outcome.result().success());
        assertNotNull(outcome.report());
        assertEquals(2026, outcome.report().year());
        assertEquals(1, facade.calls);
        assertEquals(2026, facade.lastYear);
    }

    @Test
    void staffAreRefusedAndTheFacadeIsNeverCalled() {
        admin.set(false);

        ReportOutcome outcome = controller.buildReport("2026");

        assertFalse(outcome.result().success());
        assertEquals("Only an Admin can build reports.", outcome.result().message());
        assertNull(outcome.report());
        assertEquals(0, facade.calls);
    }

    @Test
    void theRoleIsCheckedOnEveryRequest() {
        admin.set(false);
        assertFalse(controller.buildReport("2026").result().success());

        admin.set(true);
        assertTrue(controller.buildReport("2026").result().success());

        admin.set(false);
        assertFalse(controller.buildReport("2026").result().success());
        assertEquals(1, facade.calls);
    }

    @Test
    void aBadYearShowsAMessageAndBuildsNothing() {
        for (String bad : List.of("", "   ", "abc", "20x6", "1999", "2101", "-5")) {
            ReportOutcome outcome = controller.buildReport(bad);

            assertFalse(outcome.result().success(), "should refuse '" + bad + "'");
            assertNull(outcome.report());
        }
        assertEquals(0, facade.calls);
        assertEquals("Year must be between 2000 and 2100.", controller.buildReport("1999").result().message());
    }

    @Test
    void aDatabaseErrorBecomesARedMessage() {
        facade.failure = new IllegalStateException("Database error: disk full");

        ReportOutcome outcome = controller.buildReport("2026");

        assertFalse(outcome.result().success());
        assertEquals("Could not build the report. Details are in logs/ripple.log.", outcome.result().message());
        assertNull(outcome.report());
    }

    @Test
    void buildingAReportAndRefusingOneAreLogged() {
        controller.buildReport("2026");
        assertTrue(controller.recentActivity().get(0).endsWith("Impact report built for 2026"));

        admin.set(false);
        controller.buildReport("2026");
        assertTrue(controller.recentActivity().get(0).endsWith("only an Admin can build reports"));
    }

    @Test
    void recentActivityIsLimitedAndNewestFirst() {
        ApplicationLogger logger = ApplicationLogger.getInstance();
        for (int i = 1; i <= ReportController.RECENT_ACTIVITY_LIMIT + 5; i++) {
            logger.info("report test entry " + i);
        }

        List<String> recent = controller.recentActivity();

        assertEquals(ReportController.RECENT_ACTIVITY_LIMIT, recent.size());
        assertTrue(recent.get(0).endsWith("report test entry " + (ReportController.RECENT_ACTIVITY_LIMIT + 5)));
    }
}
