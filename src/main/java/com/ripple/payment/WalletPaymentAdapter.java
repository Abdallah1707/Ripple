package com.ripple.payment;

import com.ripple.service.ValidationException;

import java.math.BigDecimal;

/**
 * Adapter pattern, Adapter: makes {@link WalletGateway} (Adaptee) work as a
 * {@link PaymentProcessor} (Target).
 */
public class WalletPaymentAdapter implements PaymentProcessor {

    private static final String PREFIX = "WALLET-";

    private final WalletGateway gateway;

    /** Creates the adapter around a gateway. */
    public WalletPaymentAdapter(WalletGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.WALLET;
    }

    @Override
    public void check(PaymentDetails details) {
        if (!details.account().matches("01[0125]\\d{8}")) {
            throw new ValidationException("Wallet number must be an Egyptian mobile number (example: 01012345678)");
        }
        if (!details.code().matches("\\d{6}")) {
            throw new ValidationException("The one-time code must be 6 digits");
        }
    }

    @Override
    public PaymentResult charge(PaymentDetails details, double amount) {
        // the gateway wants +20 numbers and gives back a number
        long answer = gateway.transfer("+2" + details.account(), details.code(), BigDecimal.valueOf(amount));
        if (answer > 0) {
            return PaymentResult.approved(PREFIX + answer);
        }
        if (answer == WalletGateway.WRONG_CODE) {
            return PaymentResult.declined("the one-time code is wrong");
        }
        return PaymentResult.declined(answer == WalletGateway.BAD_AMOUNT
                ? "the amount is not valid" : "wallet error " + answer);
    }

    @Override
    public boolean refund(String reference) {
        return reference.matches(PREFIX + "\\d{1,18}")
                && gateway.cancel(Long.parseLong(reference.substring(PREFIX.length())));
    }
}
