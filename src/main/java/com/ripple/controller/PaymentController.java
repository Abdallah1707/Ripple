package com.ripple.controller;

import com.ripple.extras.DonationOptions;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.Donation;
import com.ripple.payment.Payment;
import com.ripple.payment.PaymentDetails;
import com.ripple.payment.PaymentMethod;
import com.ripple.service.InputValidator;
import com.ripple.service.PaymentService;
import com.ripple.service.ValidationException;

import java.util.List;

/** Controller for paying online donations and the payment history. */
public class PaymentController {

    private final PaymentService paymentService;

    /** Creates the controller. */
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Takes the payment and records the online donation. */
    public Result payOnline(int donorId, int typeId, String amount, PaymentMethod method, String account,
                            String expiry, String code, boolean urgent, String honoree, boolean anonymous) {
        try {
            Donation donation = paymentService.payForDonation(donorId, typeId,
                    InputValidator.parseDouble(amount, "Amount"),
                    new PaymentDetails(method, account, expiry, code),
                    new DonationOptions(urgent, honoree, anonymous));
            return Result.ok("Payment approved. Donation " + donation.getReceiptNumber() + " recorded");
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not complete the payment because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** All payments, newest first. */
    public List<Payment> listPayments() {
        return paymentService.findAllPayments();
    }
}
