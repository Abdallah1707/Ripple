package com.ripple.controller;

import com.ripple.TestDatabase;
import com.ripple.model.Beneficiary;
import com.ripple.repository.BeneficiaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for BeneficiaryController. */
class BeneficiaryControllerTest {

    @TempDir
    Path tempDir;

    private BeneficiaryController controller;

    @BeforeEach
    void setUp() {
        controller = new BeneficiaryController(new BeneficiaryRepository(TestDatabase.create(tempDir)));
    }

    @Test
    void addEditAndDeleteWork() {
        assertTrue(controller.saveBeneficiary(null, "Hoda Mahmoud", "", "01098765432", "12 Nile St",
                "Food parcels").success());
        Beneficiary saved = controller.listBeneficiaries().getFirst();
        assertEquals("12 Nile St", saved.getAddress());
        assertEquals("Food parcels", saved.getNeeds());

        assertTrue(controller.saveBeneficiary(saved.getId(), "Hoda Mahmoud", "", "01098765432", "5 Giza Rd",
                "School fees").success());
        Beneficiary reloaded = controller.listBeneficiaries().getFirst();
        assertEquals("5 Giza Rd", reloaded.getAddress());
        assertEquals(1, controller.listBeneficiaries().size());

        assertTrue(controller.deleteBeneficiary(saved.getId()).success());
        assertTrue(controller.listBeneficiaries().isEmpty());
    }

    @Test
    void nameIsRequiredAndContactDetailsAreCheckedWhenFilledIn() {
        assertEquals("Name is required", controller.saveBeneficiary(null, "", "", "", "", "").message());
        assertFalse(controller.saveBeneficiary(null, "Hoda", "bad-email", "", "", "").success());
        assertFalse(controller.saveBeneficiary(null, "Hoda", "", "abc", "", "").success());
        assertTrue(controller.listBeneficiaries().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "01012345678, hoda@example.com, true",
            "01012345678, '', true",
            "'', hoda@example.com, true",
            "'', '', false",
            "01012345678?, hoda@example.com, false",
            "01012345678, bad-email, false",
            "01012345678?, '', false",
            "'', bad-email, false",
            "'   ', hoda@example.com, true",
            "01012345678, '   ', true",
            "'   ', '   ', false"
    })
    void contactRulesApplyWhenAddingAndEditing(String phone, String email, boolean accepted) {
        Result added = controller.saveBeneficiary(null, "New beneficiary", email, phone, "", "");
        assertEquals(accepted, added.success(), added.message());
        assertEquals(accepted ? 1 : 0, controller.listBeneficiaries().size());

        assertTrue(controller.saveBeneficiary(null, "Original", "", "01098765432", "", "").success());
        Beneficiary original = controller.listBeneficiaries().stream()
                .filter(beneficiary -> beneficiary.getName().equals("Original")).findFirst().orElseThrow();
        Result edited = controller.saveBeneficiary(original.getId(), "Edited", email, phone, "", "");
        assertEquals(accepted, edited.success(), edited.message());
        if (!accepted) {
            Beneficiary saved = controller.listBeneficiaries().getFirst();
            assertEquals("Original", saved.getName());
            assertEquals("01098765432", saved.getPhone());
        }
        if (phone.isBlank() && email.isBlank()) {
            String message = "Please provide at least one contact method: phone number or email address.";
            assertEquals(message, added.message());
            assertEquals(message, edited.message());
        }
    }

    @Test
    void phoneMustContainExactlyElevenDigitsAndNoOtherCharacters() {
        for (String phone : new String[]{"01012345678a", "01012345678?", "01012345678@", "010 12345678"}) {
            assertEquals("Phone number must contain digits only.",
                    controller.saveBeneficiary(null, "Hoda", "", phone, "", "").message());
        }
        for (String phone : new String[]{"0101234567", "010123456789"}) {
            assertEquals("Phone number must contain exactly 11 digits.",
                    controller.saveBeneficiary(null, "Hoda", "", phone, "", "").message());
        }
        assertTrue(controller.listBeneficiaries().isEmpty());
        assertTrue(controller.saveBeneficiary(null, "Hoda", "", "01012345678", "", "").success());
        assertEquals("01012345678", controller.listBeneficiaries().getFirst().getPhone());
    }
}
