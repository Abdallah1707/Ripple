package com.ripple.communication;

import java.util.regex.Pattern;

/**
 * Adapter pattern, Adaptee: stands in for an outside WhatsApp service.
 * Its methods don't match ours on purpose. Nothing is really sent.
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

    /** Sends a text and returns a status code. */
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
