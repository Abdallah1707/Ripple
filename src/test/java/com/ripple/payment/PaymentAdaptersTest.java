package com.ripple.payment;

import com.ripple.service.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the card and wallet adapters. */
class PaymentAdaptersTest {

    private static final String GOOD_CARD = "4242 4242 4242 4242";

    private final CardPaymentAdapter card = new CardPaymentAdapter(new CardGateway());
    private final WalletPaymentAdapter wallet = new WalletPaymentAdapter(new WalletGateway());

    private static String expiry(int monthsFromNow) {
        return YearMonth.now().plusMonths(monthsFromNow).format(DateTimeFormatter.ofPattern("MM/yy"));
    }

    private static PaymentDetails card(String number, String expiry, String cvv) {
        return new PaymentDetails(PaymentMethod.CARD, number, expiry, cvv);
    }

    private static PaymentDetails wallet(String number, String code) {
        return new PaymentDetails(PaymentMethod.WALLET, number, "", code);
    }

    @Test
    void aValidCardIsAcceptedUntilTheEndOfItsMonth() {
        assertDoesNotThrow(() -> card.check(card(GOOD_CARD, expiry(0), "123")));
        assertThrows(ValidationException.class, () -> card.check(card(GOOD_CARD, expiry(-1), "123")));
    }

    @Test
    void wrongCardDetailsAreRefused() {
        assertThrows(ValidationException.class, () -> card.check(card("4242 4242 4242 4241", expiry(5), "123")));
        assertThrows(ValidationException.class, () -> card.check(card("", expiry(5), "123")));
        assertThrows(ValidationException.class, () -> card.check(card(GOOD_CARD, "13/40", "123")));
        assertThrows(ValidationException.class, () -> card.check(card(GOOD_CARD, "", "123")));
        assertThrows(ValidationException.class, () -> card.check(card(GOOD_CARD, expiry(5), "12")));
    }

    @Test
    void theCardAdapterSendsPiastresAndTranslatesTheAnswer() {
        long[] sent = new long[1];
        CardPaymentAdapter adapter = new CardPaymentAdapter(new CardGateway() {
            @Override
            public String authorize(String cardNumber, int month, int year, String cvv, long piastres) {
                sent[0] = piastres;
                assertEquals("4242424242424242", cardNumber);
                assertEquals(8, month);
                assertEquals(2099, year);
                return APPROVED + "X1";
            }
        });

        PaymentResult result = adapter.charge(card(GOOD_CARD, "08/99", "123"), 19.99);

        assertEquals(1999, sent[0]);
        assertEquals(PaymentResult.approved("X1"), result);
    }

    @Test
    void theDeclinedTestCardGivesAReason() {
        PaymentDetails details = card(CardGateway.DECLINED_CARD, expiry(5), "123");
        card.check(details); // the number itself is valid

        PaymentResult result = card.charge(details, 100);

        assertFalse(result.approved());
        assertEquals("not enough money on the card", result.reason());
    }

    @Test
    void walletDetailsAreChecked() {
        assertDoesNotThrow(() -> wallet.check(wallet("010 1234 5678", "123456")));
        assertThrows(ValidationException.class, () -> wallet.check(wallet("0131234567", "123456")));
        assertThrows(ValidationException.class, () -> wallet.check(wallet("01012345678", "12345")));
    }

    @Test
    void theWalletAdapterTranslatesBothAnswers() {
        PaymentResult good = wallet.charge(wallet("01012345678", "123456"), 50);
        PaymentResult bad = wallet.charge(wallet("01012345678", WalletGateway.REFUSED_CODE), 50);

        assertTrue(good.approved());
        assertTrue(good.reference().startsWith("WALLET-"));
        assertEquals("the one-time code is wrong", bad.reason());
    }

    @Test
    void aPaymentCanBeRefundedOnce() {
        String cardReference = card.charge(card(GOOD_CARD, expiry(5), "123"), 10).reference();
        String walletReference = wallet.charge(wallet("01012345678", "123456"), 10).reference();

        assertTrue(card.refund(cardReference));
        assertFalse(card.refund(cardReference));
        assertTrue(wallet.refund(walletReference));
        assertFalse(wallet.refund(walletReference));
        assertFalse(wallet.refund("CARD-1"));
    }

    @Test
    void theDetailsNeverPrintTheNumberOrTheCode() {
        String text = card(GOOD_CARD, "08/99", "987").toString();

        assertEquals("Card **** 4242", text);
    }
}
