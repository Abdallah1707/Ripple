package com.ripple.payment;

/**
 * What the donor pays with. The account is a card or wallet number, and the code is
 * the card's CVV or the wallet's one-time code. This is never saved or logged.
 */
public record PaymentDetails(PaymentMethod method, String account, String expiry, String code) {

    /** Removes spaces and dashes, null becomes empty. */
    public PaymentDetails {
        account = account == null ? "" : account.replaceAll("[\\s-]", "");
        expiry = expiry == null ? "" : expiry.trim();
        code = code == null ? "" : code.trim();
    }

    /** The account with only its last 4 digits, like **** 4242. This is what gets saved. */
    public String maskedAccount() {
        return "**** " + (account.length() <= 4 ? "" : account.substring(account.length() - 4));
    }

    /** Hides the number and the code, in case this ends up in a log. */
    @Override
    public String toString() {
        return method + " " + maskedAccount();
    }
}
