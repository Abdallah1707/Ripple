package com.ripple.service;

import com.ripple.model.Distribution;
import com.ripple.repository.BeneficiaryRepository;
import com.ripple.repository.DistributionRepository;

import java.time.LocalDate;
import java.util.List;

/** Command pattern receiver that checks and saves distributions. */
public class DistributionService {

    private final DistributionRepository distributions;
    private final BeneficiaryRepository beneficiaries;

    public DistributionService(DistributionRepository distributions, BeneficiaryRepository beneficiaries) {
        this.distributions = distributions;
        this.beneficiaries = beneficiaries;
    }

    public List<Distribution> listDistributions() {
        return distributions.findAll();
    }

    /** Checks and saves a new distribution or restores one with its original id. */
    public Distribution record(Distribution distribution) {
        if (!beneficiaries.exists(distribution.beneficiaryId())) {
            throw new ValidationException("Choose an existing beneficiary.");
        }
        if (distribution.item() == null || distribution.item().isBlank()) {
            throw new ValidationException("Item is required.");
        }
        if (distribution.quantity() <= 0) {
            throw new ValidationException("Quantity must be above 0.");
        }
        if (!Double.isFinite(distribution.estimatedValue()) || distribution.estimatedValue() < 0) {
            throw new ValidationException("Estimated value must be a number of 0 or more.");
        }
        LocalDate date = distribution.distributedOn();
        if (date == null || date.isAfter(LocalDate.now())) {
            throw new ValidationException("Enter a distribution date of today or earlier.");
        }
        return distributions.insert(distribution);
    }

    public Distribution remove(int id) {
        Distribution removed = distributions.delete(id);
        if (removed == null) {
            throw new ValidationException("That distribution no longer exists.");
        }
        return removed;
    }
}
