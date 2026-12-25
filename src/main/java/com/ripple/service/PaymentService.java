package com.ripple.service;

import com.ripple.extras.DonationOptions;
import com.ripple.factory.DonationRequest;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.ChequeDonation;
import com.ripple.model.Donation;
import com.ripple.model.DonationMethod;
import com.ripple.model.OnlineDonation;
import com.ripple.payment.Payment;
import com.ripple.payment.PaymentDetails;
import com.ripple.payment.PaymentMethod;
import com.ripple.payment.PaymentProcessor;
import com.ripple.payment.PaymentResult;
import com.ripple.payment.PaymentStatus;
import com.ripple.repository.PaymentRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Takes the payment for an online donation and then records the donation.
 * A declined payment records no donation, and a payment whose donation
 * can't be saved is refunded.
 */
public class PaymentService {

    /** Used to check a donation before its real reference exists. */
    private static final String PENDING = "PENDING";

    private final Map<PaymentMethod, PaymentProcessor> processors;
    private final PaymentRepository paymentRepository;
    private final DonationService donationService;

    /** Creates the service. */
    public PaymentService(Map<PaymentMethod, PaymentProcessor> processors, PaymentRepository paymentRepository,
                          DonationService donationService) {
        this.processors = processors;
        this.paymentRepository = paymentRepository;
        this.donationService = donationService;
    }

    /**
     * Checks everything, charges the donor, then records the donation with the payment's
     * reference. Throws ValidationException if something is wrong or the payment is declined.
     */
    public Donation payForDonation(int donorId, int donationTypeId, double amount, PaymentDetails details,
                                   DonationOptions options) {
        PaymentProcessor processor = details == null || details.method() == null
                ? null : processors.get(details.method());
        if (processor == null) {
            throw new ValidationException("Please choose how to pay");
        }
        // check the donation first, so nobody is charged for one we can't record
        Donation checked = donationService.checkDonation(DonationMethod.ONLINE, donorId, donationTypeId,
                request(amount, PENDING), options);
        if (BigDecimal.valueOf(amount).stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Amount can have at most 2 decimal places");
        }
        processor.check(details);

        PaymentResult result = processor.charge(details, amount);
        int paymentId;
        try {
            // the display name is hidden for anonymous donations
            paymentId = paymentRepository.insert(checked.getDonorDisplayName(), details, amount, result);
        } catch (RuntimeException e) {
            if (result.approved()) {
                refund(processor, result.reference());
            }
            throw e;
        }
        if (!result.approved()) {
            ApplicationLogger.getInstance().info(details.method() + " payment declined: " + result.reason());
            throw new ValidationException("Payment declined: " + result.reason() + ". No donation was recorded");
        }

        ApplicationLogger.getInstance().info(details.method() + " payment approved, ref " + result.reference());

        Donation donation;
        try {
            donation = donationService.recordDonation(DonationMethod.ONLINE, donorId, donationTypeId,
                    request(amount, result.reference()), options);
        } catch (RuntimeException e) {
            if (refund(processor, result.reference())) {
                markRefunded(paymentId);
            }
            throw e;
        }
        try {
            paymentRepository.linkReceipt(paymentId, donation.getReceiptNumber());
        } catch (IllegalStateException e) {
            // the money and the donation are both fine, only the history misses the receipt number
            ApplicationLogger.getInstance().error("Payment " + result.reference() + " has no receipt number: "
                    + e.getMessage());
        }
        return donation;
    }

    /**
     * All money received, newest first: card and wallet payments (also declined ones) plus
     * cash and cheque donations. In-kind donations are goods, so they are left out.
     */
    public List<Payment> findAllPayments() {
        List<Payment> payments = new ArrayList<>(paymentRepository.findAll());
        Set<String> paidOnline = payments.stream().map(Payment::reference).collect(Collectors.toSet());
        for (Donation donation : donationService.findAllDonations()) {
            String reference = switch (donation.getBase()) { // plain donation without decorators
                case ChequeDonation cheque -> cheque.getChequeNumber();
                case OnlineDonation online -> online.getTransactionReference();
                default -> "";
            };
            boolean alreadyListed = donation.getMethod() == DonationMethod.ONLINE && paidOnline.contains(reference);
            if (donation.getMethod() != DonationMethod.IN_KIND && !alreadyListed) {
                payments.add(new Payment(donation.getDonorDisplayName(), donation.getMethod().getLabel(), "",
                        donation.getValue(), PaymentStatus.PAID, reference, "", donation.getReceiptNumber(),
                        donation.getCreatedAt()));
            }
        }
        payments.sort(Comparator.comparing(Payment::createdAt).reversed());
        return payments;
    }

    private static boolean refund(PaymentProcessor processor, String reference) {
        boolean refunded = processor.refund(reference);
        if (refunded) {
            ApplicationLogger.getInstance().info("Payment " + reference + " refunded");
        } else {
            ApplicationLogger.getInstance().error("Payment " + reference + " could not be refunded");
        }
        return refunded;
    }

    private void markRefunded(int paymentId) {
        try {
            paymentRepository.markRefunded(paymentId, "the donation could not be saved");
        } catch (IllegalStateException e) {
            // keep the first error, it explains what went wrong
            ApplicationLogger.getInstance().error("Payment #" + paymentId + " was refunded but still shows as Paid: "
                    + e.getMessage());
        }
    }

    private static DonationRequest request(double amount, String reference) {
        return new DonationRequest(amount, reference, null, 0, 0, null);
    }
}
