package com.ripple.payment;

/** Ways to pay for an online donation. */
public enum PaymentMethod {
    CARD("Card"),
    WALLET("Mobile wallet");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    /** Name shown to the user. */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label; // shown in combo boxes
    }
}
