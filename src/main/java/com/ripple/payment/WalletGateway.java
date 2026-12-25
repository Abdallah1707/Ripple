package com.ripple.payment;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Adapter pattern, Adaptee: stands in for an outside mobile wallet company.
 * Its methods are different from the card company's. No real money is taken.
 */
public class WalletGateway {

    /** The one-time code was wrong. */
    public static final long WRONG_CODE = -1;
    /** The amount is not more than 0. */
    public static final long BAD_AMOUNT = -2;
    /** Test code that is always refused. Any other 6 digits are accepted. */
    public static final String REFUSED_CODE = "000000";

    /** Transfers that can still be cancelled. */
    private final Set<Long> transfers = new HashSet<>();
    private long lastNumber = System.currentTimeMillis();

    /** Moves the money and returns a transfer number, or a negative error code. */
    public long transfer(String internationalNumber, String oneTimeCode, BigDecimal pounds) {
        if (pounds.signum() <= 0) {
            return BAD_AMOUNT;
        }
        if (REFUSED_CODE.equals(oneTimeCode)) {
            return WRONG_CODE;
        }
        lastNumber++;
        transfers.add(lastNumber);
        return lastNumber;
    }

    /** Cancels a transfer. */
    public boolean cancel(long transferNumber) {
        return transfers.remove(transferNumber);
    }
}
