package com.ripple.communication;

import com.ripple.model.ContactChannel;
import com.ripple.model.Contactable;

/**
 * Adapter pattern, Adapter: lets Ripple send WhatsApp messages through {@link WhatsAppGateway},
 * whose methods don't match ours.
 * <p>
 * Target = {@link CommunicationStrategy}. Adaptee = {@link WhatsAppGateway}.
 * Client = {@link CommunicationService}, which uses this like any other channel and did not change.
 * The adapter does the translation:
 * <ul>
 *     <li>local phone number to international format ({@code 01012345678} to {@code +201012345678})</li>
 *     <li>subject and body to one text</li>
 *     <li>the gateway's number code to a {@link DeliveryResult}</li>
 * </ul>
 */
public class WhatsAppAdapter implements CommunicationStrategy {

    /** Country code used for local numbers (Egypt). */
    public static final String COUNTRY_CODE = "20";

    private final WhatsAppGateway gateway;

    /** Creates the adapter around a gateway. */
    public WhatsAppAdapter(WhatsAppGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public ContactChannel getChannel() {
        return ContactChannel.WHATSAPP;
    }

    @Override
    public String addressOf(Contactable recipient) {
        return recipient.getPhone(); // WhatsApp uses the phone number
    }

    @Override
    public boolean isValidAddress(String address) {
        return toInternational(address) != null;
    }

    @Override
    public DeliveryResult send(Message message) {
        String number = toInternational(message.address());
        int code = gateway.pushText(number, toText(message.subject(), message.body()));
        return switch (code) {
            case WhatsAppGateway.OK -> DeliveryResult.simulated("WhatsApp to " + number);
            case WhatsAppGateway.INVALID_NUMBER -> DeliveryResult.failed("WhatsApp rejected the number");
            case WhatsAppGateway.INVALID_TEXT -> DeliveryResult.failed("message is empty or longer than "
                    + WhatsAppGateway.MAX_TEXT_LENGTH + " characters");
            default -> DeliveryResult.failed("WhatsApp error code " + code);
        };
    }

    /**
     * Turns a phone number into international format, or returns null if it can't.
     * {@code 01012345678} and {@code +201012345678} both give {@code +201012345678}.
     */
    static String toInternational(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("[\\s-]", "");
        if (digits.matches("0\\d{10}")) {
            return "+" + COUNTRY_CODE + digits.substring(1); // local number: drop the 0
        }
        if (digits.matches("\\+\\d{8,15}")) {
            return digits; // already international
        }
        return null;
    }

    /** WhatsApp has no subject, so it goes on the first line, in bold. */
    static String toText(String subject, String body) {
        if (subject == null || subject.isBlank()) {
            return body;
        }
        return "*" + subject.trim() + "*" + System.lineSeparator() + body;
    }
}
