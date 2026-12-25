package com.ripple.payment;

/** What happened to a payment. */
public enum PaymentStatus {
    PAID("Paid"),
    DECLINED("Declined"),
    REFUNDED("Refunded");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
