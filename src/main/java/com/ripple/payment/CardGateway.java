package com.ripple.payment;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Adapter pattern, Adaptee: stands in for an outside card company.
 * Its methods don't match ours on purpose. No real money is taken.
 */
public class CardGateway {

    /** Starts every approved answer, followed by the reference. */
    public static final String APPROVED = "APPROVED:";
    /** The answer when the card has no money. */
    public static final String NO_FUNDS = "ERR_FUNDS";
    /** The answer when the amount is not more than 0. */
    public static final String BAD_AMOUNT = "ERR_AMOUNT";
    /** Test card that is always declined. Any other valid number is approved. */
    public static final String DECLINED_CARD = "4000000000000002";

    /** References that can still be refunded. */
    private final Set<String> captured = new HashSet<>();

    /** Charges a card in piastres and returns a text answer. */
    public String authorize(String cardNumber, int month, int year, String cvv, long piastres) {
        if (piastres <= 0) {
            return BAD_AMOUNT;
        }
        if (DECLINED_CARD.equals(cardNumber)) {
            return NO_FUNDS;
        }
        String reference = "CARD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                .toUpperCase(Locale.ROOT);
        captured.add(reference);
        return APPROVED + reference;
    }

    /** Cancels a charge. */
    public boolean reverse(String reference) {
        return captured.remove(reference);
    }
}
