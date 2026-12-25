package com.ripple.payment;

import java.time.LocalDateTime;

/**
 * One row of the payment history: a card or wallet payment, or cash or a cheque that was
 * received. The account is masked, and empty for cash and cheques. The receipt number is
 * empty when no donation was recorded.
 */
public record Payment(String donorName, String paidWith, String maskedAccount, double amount,
                      PaymentStatus status, String reference, String reason, String receiptNumber,
                      LocalDateTime createdAt) {
}
