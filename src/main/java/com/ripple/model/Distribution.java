package com.ripple.model;

import java.time.LocalDate;

/** Records what a beneficiary received and the outcome. */
public record Distribution(int id, int beneficiaryId, String item, int quantity,
                           double estimatedValue, LocalDate distributedOn, String outcome) {
}
