package com.ripple.controller;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.Beneficiary;
import com.ripple.repository.BeneficiaryRepository;
import com.ripple.service.InputValidator;
import com.ripple.service.ValidationException;

import java.util.List;

/**
 * Controller for the Beneficiaries screen.
 */
public class BeneficiaryController {

    private final BeneficiaryRepository beneficiaryRepository;

    /** Creates the controller. */
    public BeneficiaryController(BeneficiaryRepository beneficiaryRepository) {
        this.beneficiaryRepository = beneficiaryRepository;
    }

    /** All beneficiaries sorted by name. */
    public List<Beneficiary> listBeneficiaries() {
        return beneficiaryRepository.findAll();
    }

    /** Adds a beneficiary if id is null, otherwise updates it. */
    public Result saveBeneficiary(Integer id, String name, String email, String phone, String address,
                                  String needs) {
        boolean adding = id == null;
        try {
            String cleanName = InputValidator.requireText(name, "Name", 1, 100);
            String validEmail = email == null || email.isBlank() ? "" : InputValidator.optionalEmail(email);
            String validPhone = cleanPhone(phone);
            if (validEmail.isEmpty() && validPhone.isEmpty()) {
                return Result.fail("Please provide at least one contact method: phone number or email address.");
            }
            Beneficiary beneficiary = new Beneficiary(adding ? 0 : id, cleanName, validEmail, validPhone,
                    clean(address), clean(needs));
            if (adding) {
                beneficiaryRepository.insert(beneficiary);
            } else {
                beneficiaryRepository.update(beneficiary);
            }
            String message = "Beneficiary '" + cleanName + "' " + (adding ? "added" : "updated");
            ApplicationLogger.getInstance().info(message);
            return Result.ok(message);
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not save the beneficiary because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** Deletes a beneficiary. */
    public Result deleteBeneficiary(int id) {
        try {
            String name = beneficiaryRepository.findAll().stream().filter(b -> b.getId() == id)
                    .map(Beneficiary::getName).findFirst().orElse("");
            if (!beneficiaryRepository.delete(id) && beneficiaryRepository.exists(id)) {
                return Result.fail("This beneficiary cannot be deleted while they have distributions.");
            }
            String message = "Beneficiary '" + name + "' deleted";
            ApplicationLogger.getInstance().info(message);
            return Result.ok(message);
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not delete the beneficiary because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    private static String cleanPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }
        if (!phone.matches("[0-9]+")) {
            throw new ValidationException("Phone number must contain digits only.");
        }
        if (phone.length() != 11) {
            throw new ValidationException("Phone number must contain exactly 11 digits.");
        }
        return phone;
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
