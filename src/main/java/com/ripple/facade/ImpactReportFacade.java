package com.ripple.facade;

import com.ripple.repository.DistributionRepository;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;

/** Facade pattern, Facade: one call collects the yearly figures from four repositories. */
public class ImpactReportFacade {

    private final DonationRepository donations;
    private final EventRepository events;
    private final DistributionRepository distributions;
    private final VolunteerHoursRepository volunteerHours;

    /** Creates the facade. */
    public ImpactReportFacade(DonationRepository donations, EventRepository events,
                              DistributionRepository distributions, VolunteerHoursRepository volunteerHours) {
        this.donations = donations;
        this.events = events;
        this.distributions = distributions;
        this.volunteerHours = volunteerHours;
    }

    /** Builds the report for a year. A year with no data gives zeros. */
    public ImpactReport buildReport(int year) {
        return new ImpactReport(year,
                donations.countInYear(year),
                donations.totalValueInYear(year),
                donations.totalValueByTypeInYear(year),
                events.countInYear(year),
                events.countCompletedInYear(year),
                events.countRegisteredInYear(year),
                events.countAttendedInYear(year),
                distributions.countInYear(year),
                distributions.totalValueInYear(year),
                distributions.beneficiariesHelpedInYear(year),
                volunteerHours.totalHoursInYear(year));
    }
}
