package com.ripple.communication;

import com.ripple.model.ContactChannel;
import com.ripple.model.Contactable;

/**
 * Adapter pattern, Adapter: makes {@link WhatsAppGateway} (Adaptee) work as a
 * {@link CommunicationStrategy} (Target).
 */
public class WhatsAppAdapter implements CommunicationStrategy {

    /** Egypt's country code. */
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

    /** Turns 01012345678 into +201012345678. Returns null if the number is wrong. */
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

    /** WhatsApp has no subject, so it goes on the first line in bold. */
    static String toText(String subject, String body) {
        if (subject == null || subject.isBlank()) {
            return body;
        }
        return "*" + subject.trim() + "*" + System.lineSeparator() + body;
    }
}
