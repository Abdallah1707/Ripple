package com.ripple.controller;

import com.ripple.facade.ImpactReport;
import com.ripple.facade.ImpactReportFacade;
import com.ripple.logging.ApplicationLogger;
import com.ripple.service.InputValidator;
import com.ripple.service.ValidationException;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Controller for the Reports screen and the client of {@link ImpactReportFacade}.
 * Only an Admin can build a report, and building one is a single call to the facade.
 */
public class ReportController {

    /** How many log lines to show. */
    public static final int RECENT_ACTIVITY_LIMIT = 10;
    /** First year that can be chosen. */
    public static final int FIRST_YEAR = 2000;
    /** Last year that can be chosen. */
    public static final int LAST_YEAR = 2100;

    private final ImpactReportFacade facade;
    private final BooleanSupplier isAdmin;
    private final ApplicationLogger logger = ApplicationLogger.getInstance();

    /**
     * Creates the controller.
     *
     * @param facade  builds the report
     * @param isAdmin tells whether the logged-in user is an Admin
     */
    public ReportController(ImpactReportFacade facade, BooleanSupplier isAdmin) {
        this.facade = facade;
        this.isAdmin = isAdmin;
    }

    /** Builds the report for the year typed on the screen. */
    public ReportOutcome buildReport(String year) {
        if (!isAdmin.getAsBoolean()) {
            logger.info("Refused a report request: only an Admin can build reports");
            return ReportOutcome.fail("Only an Admin can build reports.");
        }
        try {
            int number = InputValidator.parseInt(year, "Year");
            if (number < FIRST_YEAR || number > LAST_YEAR) {
                return ReportOutcome.fail("Year must be between " + FIRST_YEAR + " and " + LAST_YEAR + ".");
            }
            ImpactReport report = facade.buildReport(number);
            logger.info("Impact report built for " + number);
            return new ReportOutcome(Result.ok("Report built for " + number + "."), report);
        } catch (ValidationException e) {
            return ReportOutcome.fail(e.getMessage());
        } catch (IllegalStateException e) {
            logger.error(e.getMessage());
            return ReportOutcome.fail("Could not build the report. Details are in logs/ripple.log.");
        }
    }

    /** The latest log lines, newest first. */
    public List<String> recentActivity() {
        return logger.getRecentEntries(RECENT_ACTIVITY_LIMIT);
    }
}
