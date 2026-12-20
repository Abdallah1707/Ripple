package com.ripple.receipt;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.ripple.document.OrganizationDocument;
import com.ripple.model.Donation;
import com.ripple.model.Donor;

/**
 * A donor's yearly tax statement: their donations to tax-deductible types in one year
 * and the total deductible amount.
 * <p>
 * Template Method pattern, Concrete Class: extends {@link OrganizationDocument} and writes the
 * four steps. The text is the same as before the pattern was added.
 */
public class TaxStatement extends OrganizationDocument {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Donor donor;
    private final int year;
    private final List<Donation> donations;

    /** Creates a statement. The donations are already filtered by donor, year and tax type. */
    public TaxStatement(Donor donor, int year, List<Donation> donations) {
        this.donor = donor;
        this.year = year;
        this.donations = List.copyOf(donations);
    }

    public Donor getDonor() {
        return donor;
    }

    public int getYear() {
        return year;
    }

    public List<Donation> getDonations() {
        return donations;
    }

    /** Total of the listed donations in EGP. */
    public double getTotalDeductible() {
        return donations.stream().mapToDouble(Donation::getValue).sum();
    }

    @Override
    protected String title() {
        return "Tax statement " + year;
    }

    @Override
    protected String recipient() {
        return "Donor: " + donor.getName(); // real name, the statement is for the donor
    }

    @Override
    protected String body() {
        if (donations.isEmpty()) {
            return String.format("No tax-deductible donations in %d.", year);
        }
        List<String> lines = new ArrayList<>();
        lines.add("Tax-deductible donations:");
        for (Donation donation : donations) {
            lines.add(String.format(Locale.US, "%s  %s  %s  %s  EGP %,.2f",
                    donation.getReceiptNumber(), donation.getCreatedAt().format(DATE_FORMAT),
                    donation.getDonationType().getName(), donation.getMethod().getLabel(), donation.getValue()));
        }
        return String.join(System.lineSeparator(), lines);
    }

    @Override
    protected String summary() {
        return String.format(Locale.US, "Total deductible amount: EGP %,.2f", getTotalDeductible());
    }
}