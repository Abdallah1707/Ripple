package com.ripple.facade;

import com.ripple.repository.DistributionRepository;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;

/**
 * Facade pattern, Facade: one call builds the yearly impact report.
 * It asks the donation, event, distribution and volunteer-hours repositories for their figures and
 * puts them in an {@link ImpactReport}, so the screen and the controller don't have to know about them.
 * It only collects and combines; the business rules stay in the services.
 */
public class ImpactReportFacade {

    private final DonationRepository donations;
    private final EventRepository events;
    private final DistributionRepository distributions;
    private final VolunteerHoursRepository volunteerHours;

    /** Creates the facade over the repositories it reads from. */
    public ImpactReportFacade(DonationRepository donations, EventRepository events,
                              DistributionRepository distributions, VolunteerHoursRepository volunteerHours) {
        this.donations = donations;
        this.events = events;
        this.distributions = distributions;
        this.volunteerHours = volunteerHours;
    }

    /** Builds the report for one calendar year. A year with no data gives zeros. */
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
