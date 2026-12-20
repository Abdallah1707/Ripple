package com.ripple.communication;

import java.util.regex.Pattern;

/**
 * Adapter pattern, Adaptee: a stand-in for an outside WhatsApp service.
 * <p>
 * It is written like someone else's code on purpose: it knows nothing about Ripple's classes,
 * wants an international number such as {@code +201012345678}, takes one block of text with
 * no subject, and answers with a number code instead of a result object.
 * {@link WhatsAppAdapter} translates between this and {@link CommunicationStrategy}.
 * Simulated, nothing is really sent.
 */
public class WhatsAppGateway {

    /** The message was accepted. */
    public static final int OK = 0;
    /** The number is not in international format. */
    public static final int INVALID_NUMBER = 1;
    /** The text is empty or longer than {@link #MAX_TEXT_LENGTH}. */
    public static final int INVALID_TEXT = 2;

    /** Longest text the service accepts. */
    public static final int MAX_TEXT_LENGTH = 4096;

    /** A plus, then 8 to 15 digits. */
    private static final Pattern INTERNATIONAL_NUMBER = Pattern.compile("^\\+\\d{8,15}$");

    /** Sends a text to an international number and returns a status code. */
    public int pushText(String internationalNumber, String text) {
        if (internationalNumber == null || !INTERNATIONAL_NUMBER.matcher(internationalNumber).matches()) {
            return INVALID_NUMBER;
        }
        if (text == null || text.isBlank() || text.length() > MAX_TEXT_LENGTH) {
            return INVALID_TEXT;
        }
        return OK;
    }
}
