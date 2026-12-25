package com.ripple.payment;

/**
 * Adapter pattern, Target: how Ripple takes a payment, whatever company is behind it.
 */
public interface PaymentProcessor {

    /** The payment method this processor handles. */
    PaymentMethod getMethod();

    /** Checks the typed details. Throws ValidationException if something is wrong. */
    void check(PaymentDetails details);

    /** Takes the money. The amount is in EGP. */
    PaymentResult charge(PaymentDetails details, double amount);

    /** Gives the money back. Returns false if the reference is unknown. */
    boolean refund(String reference);
}
