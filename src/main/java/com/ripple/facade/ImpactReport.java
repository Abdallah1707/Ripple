package com.ripple.facade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Facade pattern: the yearly figures built by {@link ImpactReportFacade}.
 * Registered and attended people are counted for completed events only.
 */
public record ImpactReport(int year,
                           int donationCount,
                           double donationTotal,
                           Map<String, Double> donationValueByType,
                           int eventCount,
                           int completedEventCount,
                           int registeredCount,
                           int attendedCount,
                           int distributionCount,
                           double distributionValue,
                           int beneficiariesHelped,
                           double volunteerHours) {

    /** Copies the map so it can't be changed. */
    public ImpactReport {
        donationValueByType = Collections.unmodifiableMap(new LinkedHashMap<>(donationValueByType));
    }

    /** Percent of registered people who attended, or 0 if nobody registered. */
    public double attendanceRate() {
        return registeredCount == 0 ? 0 : 100.0 * attendedCount / registeredCount;
    }
}
