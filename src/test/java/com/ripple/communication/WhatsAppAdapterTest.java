package com.ripple.communication;

import com.ripple.model.Beneficiary;
import com.ripple.model.ContactChannel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the adapter translates between Ripple and the WhatsApp gateway. */
class WhatsAppAdapterTest {

    /** A gateway that remembers what it was given and answers with a chosen code. */
    private static final class RecordingGateway extends WhatsAppGateway {
        private final int code;
        private String number;
        private String text;

        RecordingGateway(int code) {
            this.code = code;
        }

        @Override
        public int pushText(String internationalNumber, String text) {
            this.number = internationalNumber;
            this.text = text;
            return code;
        }
    }

    @ParameterizedTest
    @CsvSource({
            "01012345678, +201012345678",
            "010 1234 5678, +201012345678",
            "010-1234-5678, +201012345678",
            "+201012345678, +201012345678",
    })
    void localNumbersBecomeInternational(String phone, String expected) {
        assertEquals(expected, WhatsAppAdapter.toInternational(phone));
    }

    @Test
    void numbersThatCantBeConvertedAreNotValid() {
        WhatsAppAdapter adapter = new WhatsAppAdapter(new WhatsAppGateway());

        assertNull(WhatsAppAdapter.toInternational(null));
        assertFalse(adapter.isValidAddress(""));
        assertFalse(adapter.isValidAddress("0101234567")); // 10 digits
        assertFalse(adapter.isValidAddress("abc"));
        assertTrue(adapter.isValidAddress("01012345678"));
    }

    @Test
    void theGatewayGetsTheInternationalNumberAndOneTextWithTheSubjectFirst() {
        RecordingGateway gateway = new RecordingGateway(WhatsAppGateway.OK);

        new WhatsAppAdapter(gateway).send(new Message("Mona", "01012345678", "Thank you", "We got it"));

        assertEquals("+201012345678", gateway.number);
        assertEquals("*Thank you*" + System.lineSeparator() + "We got it", gateway.text);
    }

    @Test
    void noSubjectMeansJustTheBody() {
        assertEquals("Hello", WhatsAppAdapter.toText("  ", "Hello"));
        assertEquals("Hello", WhatsAppAdapter.toText(null, "Hello"));
    }

    @Test
    void eachGatewayCodeBecomesTheRightResult() {
        Message message = new Message("Mona", "01012345678", "Hi", "Hello");

        DeliveryResult sent = new WhatsAppAdapter(new RecordingGateway(WhatsAppGateway.OK)).send(message);
        assertTrue(sent.success());
        assertEquals(DeliveryResult.SIMULATED, sent.status());
        assertEquals("WhatsApp to +201012345678", sent.detail());

        DeliveryResult badNumber = new WhatsAppAdapter(new RecordingGateway(WhatsAppGateway.INVALID_NUMBER))
                .send(message);
        assertFalse(badNumber.success());
        assertEquals("WhatsApp rejected the number", badNumber.detail());

        DeliveryResult badText = new WhatsAppAdapter(new RecordingGateway(WhatsAppGateway.INVALID_TEXT))
                .send(message);
        assertFalse(badText.success());
        assertTrue(badText.detail().contains(String.valueOf(WhatsAppGateway.MAX_TEXT_LENGTH)));

        DeliveryResult unknown = new WhatsAppAdapter(new RecordingGateway(99)).send(message);
        assertFalse(unknown.success());
        assertEquals("WhatsApp error code 99", unknown.detail());
    }

    @Test
    void theRealGatewayChecksTheNumberAndTheText() {
        WhatsAppGateway gateway = new WhatsAppGateway();

        assertEquals(WhatsAppGateway.OK, gateway.pushText("+201012345678", "Hello"));
        assertEquals(WhatsAppGateway.INVALID_NUMBER, gateway.pushText("01012345678", "Hello")); // not international
        assertEquals(WhatsAppGateway.INVALID_TEXT, gateway.pushText("+201012345678", " "));
        assertEquals(WhatsAppGateway.INVALID_TEXT,
                gateway.pushText("+201012345678", "x".repeat(WhatsAppGateway.MAX_TEXT_LENGTH + 1)));
    }

    @Test
    void itUsesThePhoneNumberOnTheWhatsAppChannel() {
        WhatsAppAdapter adapter = new WhatsAppAdapter(new WhatsAppGateway());

        assertEquals(ContactChannel.WHATSAPP, adapter.getChannel());
        assertEquals("01234567890", adapter.addressOf(new Beneficiary(1, "Hassan", "", "01234567890", "", "")));
    }
}
