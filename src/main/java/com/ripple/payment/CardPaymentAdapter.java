package com.ripple.payment;

import com.ripple.service.ValidationException;

import java.time.YearMonth;

/**
 * Adapter pattern, Adapter: makes {@link CardGateway} (Adaptee) work as a
 * {@link PaymentProcessor} (Target).
 */
public class CardPaymentAdapter implements PaymentProcessor {

    private final CardGateway gateway;

    /** Creates the adapter around a gateway. */
    public CardPaymentAdapter(CardGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.CARD;
    }

    @Override
    public void check(PaymentDetails details) {
        if (!details.account().matches("\\d{13,19}") || !passesLuhn(details.account())) {
            throw new ValidationException("Card number is not valid");
        }
        if (parseExpiry(details.expiry()).isBefore(YearMonth.now())) {
            throw new ValidationException("This card has expired");
        }
        if (!details.code().matches("\\d{3,4}")) {
            throw new ValidationException("CVV must be 3 or 4 digits");
        }
    }

    @Override
    public PaymentResult charge(PaymentDetails details, double amount) {
        YearMonth expiry = parseExpiry(details.expiry());
        // the gateway counts in piastres
        String answer = gateway.authorize(details.account(), expiry.getMonthValue(), expiry.getYear(),
                details.code(), Math.round(amount * 100));
        if (answer.startsWith(CardGateway.APPROVED)) {
            return PaymentResult.approved(answer.substring(CardGateway.APPROVED.length()));
        }
        return PaymentResult.declined(switch (answer) {
            case CardGateway.NO_FUNDS -> "not enough money on the card";
            case CardGateway.BAD_AMOUNT -> "the amount is not valid";
            default -> "card error " + answer;
        });
    }

    @Override
    public boolean refund(String reference) {
        return gateway.reverse(reference);
    }

    /** Turns "08/29" into August 2029. */
    static YearMonth parseExpiry(String text) {
        if (!text.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw new ValidationException("Expiry must look like MM/YY (example: 08/29)");
        }
        return YearMonth.of(2000 + Integer.parseInt(text.substring(3)), Integer.parseInt(text.substring(0, 2)));
    }

    /** The checksum every real card number passes. Catches typing mistakes. */
    static boolean passesLuhn(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(digits.length() - 1 - i) - '0';
            if (i % 2 == 1) { // double every second digit from the right
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
        }
        return sum % 10 == 0;
    }
}
