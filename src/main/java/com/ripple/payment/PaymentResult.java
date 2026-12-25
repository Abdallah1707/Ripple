package com.ripple.payment;

/** The answer to a charge: a reference if it was approved, or the reason it was declined. */
public record PaymentResult(boolean approved, String reference, String reason) {

    /** The money was taken. */
    public static PaymentResult approved(String reference) {
        return new PaymentResult(true, reference, "");
    }

    /** The money was not taken. */
    public static PaymentResult declined(String reason) {
        return new PaymentResult(false, "", reason);
    }
}
