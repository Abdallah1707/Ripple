package com.ripple.controller;

import com.ripple.facade.ImpactReport;

/** The message for the Reports screen, and the report (null if it failed). */
public record ReportOutcome(Result result, ImpactReport report) {

    /** A failed request with no report. */
    public static ReportOutcome fail(String message) {
        return new ReportOutcome(Result.fail(message), null);
    }
}
