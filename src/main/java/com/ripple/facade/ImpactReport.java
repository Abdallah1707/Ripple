package com.ripple.facade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Facade pattern, result: the figures of one year, collected by {@link ImpactReportFacade}.
 *
 * @param year                 the year the figures are for
 * @param donationCount        number of donations made in the year
 * @param donationTotal        total value of those donations
 * @param donationValueByType  value for every donation type, sorted by type name
 * @param eventCount           number of events held in the year
 * @param completedEventCount  how many of those events reached the Completed stage
 * @param registeredCount      people registered for the completed events
 * @param attendedCount        people who attended the completed events
 * @param distributionCount    number of distributions made in the year
 * @param distributionValue    estimated value of those distributions
 * @param beneficiariesHelped  how many different beneficiaries received something
 * @param volunteerHours       hours the volunteers worked in the year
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

    /** Percent of registered people who attended the completed events. 0 when nobody registered. */
    public double attendanceRate() {
        return registeredCount == 0 ? 0 : 100.0 * attendedCount / registeredCount;
    }
}
