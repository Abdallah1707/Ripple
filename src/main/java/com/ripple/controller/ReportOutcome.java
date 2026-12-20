package com.ripple.controller;

import com.ripple.facade.ImpactReport;

/**
 * What the Reports screen gets back: the message for the status bar and, when it worked, the report.
 *
 * @param result the success or error message
 * @param report the report, or {@code null} when the request failed
 */
public record ReportOutcome(Result result, ImpactReport report) {

    /** A failed request with no report. */
    public static ReportOutcome fail(String message) {
        return new ReportOutcome(Result.fail(message), null);
    }
}
