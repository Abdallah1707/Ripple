package com.ripple.service;

import com.ripple.TestDatabase;
import com.ripple.TestFactories;
import com.ripple.extras.DonationOptions;
import com.ripple.factory.DonationFactory;
import com.ripple.factory.DonationRequest;
import com.ripple.model.CashDonation;
import com.ripple.model.ContactChannel;
import com.ripple.model.Donation;
import com.ripple.model.DonationMethod;
import com.ripple.model.Donor;
import com.ripple.model.InKindDonation;
import com.ripple.model.OnlineDonation;
import com.ripple.observer.DonationObserver;
import com.ripple.receipt.TaxStatement;
import com.ripple.repository.Database;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.DonationTypeRepository;
import com.ripple.repository.DonorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for DonationService. */
class DonationServiceTest {

    /** Counts how many times it was called. */
    private static class CountingObserver implements DonationObserver {
        int calls = 0;
        Donation last;

        @Override
        public void update(Donation donation) {
            calls++;
            last = donation;
        }
    }

    /** Always throws. */
    private static class BrokenObserver implements DonationObserver {
        @Override
        public void update(Donation donation) {
            throw new IllegalStateException("broken on purpose");
        }
    }

    @TempDir
    Path tempDir;

    private DonationService service;
    private Donor donor;
    private int typeId;
    private DonationTypeRepository types;
    private CountingObserver observer;

    @BeforeEach
    void setUp() {
        Database db = TestDatabase.create(tempDir);
        Map<DonationMethod, DonationFactory> factories = TestFactories.all();
        types = new DonationTypeRepository(db);
        service = new DonationService(factories, new DonorRepository(db),
                new DonationRepository(db, factories), types);
        donor = service.registerDonor("Mona Ali", "mona@example.com", "", "", ContactChannel.EMAIL);
        typeId = types.findAll().get(0).getId();
        observer = new CountingObserver();
        service.registerObserver(observer);
    }

    private DonationRequest cash(double amount) {
        return new DonationRequest(amount, null, null, 0, 0, null);
    }

    // ---- donation extras ----

    @Test
    void chosenExtrasDecorateTheDonationBeforeObserversHearOfIt() {
        Donation donation = service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(500),
                new DonationOptions(true, "Hana Ali", true));

        assertTrue(donation.isUrgent() && donation.isAnonymous());
        assertEquals("URGENT: Cash donation of EGP 500.00 (gift in honor of Hana Ali)", donation.describe());
        assertSame(donation, observer.last); // gets the decorated donation
        assertEquals("Anonymous donor", observer.last.getDonorDisplayName());
        assertEquals("Mona Ali", observer.last.getDonor().getName()); // real donor is still there
    }

    @Test
    void aGiftNeedsARealHonoreeNameAndNothingIsSavedOtherwise() {
        assertThrows(ValidationException.class, () -> service.recordDonation(DonationMethod.CASH,
                donor.getId(), typeId, cash(500), new DonationOptions(false, "H", false)));
        assertThrows(ValidationException.class, () -> service.recordDonation(DonationMethod.CASH,
                donor.getId(), typeId, cash(500), null));

        assertEquals(0, observer.calls);
        assertTrue(service.findAllDonations().isEmpty());
    }

    // ---- donor rules ----

    @Test
    void registerDonorSavesDonorWithPreferredChannel() {
        Donor saved = service.registerDonor("  Omar  ", "", "010 1234 5678", "", ContactChannel.SMS);
        assertTrue(saved.getId() > 0);
        assertEquals("Omar", saved.getName());
        assertEquals(ContactChannel.SMS, service.findAllDonors().stream()
                .filter(d -> d.getId() == saved.getId()).findFirst().orElseThrow().getPreferredChannel());
    }

    @Test
    void donorNameIsRequired() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("   ", "a@b.com", "", "", ContactChannel.EMAIL));
    }

    @Test
    void emailDonorNeedsValidEmail() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "not-an-email", "", "", ContactChannel.EMAIL));
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "", "", "", ContactChannel.EMAIL));
    }

    @Test
    void smsDonorNeedsValidPhone() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "sara@example.com", "abc", "", ContactChannel.SMS));
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "sara@example.com", "", "", ContactChannel.SMS));
    }

    @Test
    void whatsAppDonorNeedsAValidPhone() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Omar", "omar@example.com", "", "", ContactChannel.WHATSAPP));
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Omar", "omar@example.com", "abc", "", ContactChannel.WHATSAPP));

        Donor saved = service.registerDonor("Omar", "", "01012345678", "", ContactChannel.WHATSAPP);
        assertEquals(ContactChannel.WHATSAPP, saved.getPreferredChannel());
    }

    @Test
    void socialDonorNeedsAValidHandle() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "", "", "", ContactChannel.SOCIAL));
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "", "", "sara_s", ContactChannel.SOCIAL)); // no @
        // handle must be valid even if another channel is preferred
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "sara@example.com", "", "@", ContactChannel.EMAIL));

        Donor saved = service.registerDonor("Sara", "", "", " @sara_s ", ContactChannel.SOCIAL);
        assertEquals("@sara_s", saved.getSocialHandle());
        assertEquals(ContactChannel.SOCIAL, saved.getPreferredChannel());
    }

    @Test
    void phoneNumberMustBeExactly11Digits() {
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "sara@example.com", "0101234567", "", ContactChannel.EMAIL));   // 10 digits
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "sara@example.com", "010123456789", "", ContactChannel.EMAIL)); // 12 digits
        assertThrows(ValidationException.class,
                () -> service.registerDonor("Sara", "", "0101234567", "", ContactChannel.SMS));
        // 11 digits is ok, spaces and dashes are ignored
        assertTrue(service.registerDonor("Sara", "sara@example.com", "01012345678", "", ContactChannel.EMAIL).getId() > 0);
        assertTrue(service.registerDonor("Omar", "", "010-1234-5678", "", ContactChannel.SMS).getId() > 0);
    }

    // ---- update and delete donors ----

    @Test
    void updateDonorSavesTheNewDetails() {
        service.updateDonor(donor.getId(), "Mona A. Ali", "", "01012345678", "", ContactChannel.SMS);

        Donor updated = service.findAllDonors().get(0);
        assertEquals(donor.getId(), updated.getId());
        assertEquals("Mona A. Ali", updated.getName());
        assertEquals(ContactChannel.SMS, updated.getPreferredChannel());
    }

    @Test
    void updateDonorUsesTheSameRulesAsRegister() {
        assertThrows(ValidationException.class,
                () -> service.updateDonor(donor.getId(), " ", "mona@example.com", "", "", ContactChannel.EMAIL));
        assertThrows(ValidationException.class,
                () -> service.updateDonor(donor.getId(), "Mona", "", "", "", ContactChannel.SMS));
        assertThrows(ValidationException.class,
                () -> service.updateDonor(9999, "Ghost", "ghost@example.com", "", "", ContactChannel.EMAIL));
        assertEquals("Mona Ali", service.findAllDonors().get(0).getName()); // unchanged
    }

    @Test
    void deleteDonorWithoutDonationsRemovesThem() {
        assertEquals("Mona Ali", service.deleteDonor(donor.getId()).getName());
        assertTrue(service.findAllDonors().isEmpty());
    }

    @Test
    void deleteDonorWithDonationsIsBlocked() {
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(100));
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(200));

        ValidationException e = assertThrows(ValidationException.class, () -> service.deleteDonor(donor.getId()));
        assertEquals("'Mona Ali' has 2 donation(s) and cannot be deleted", e.getMessage());
        assertEquals(1, service.findAllDonors().size());
    }

    // ---- each kind of donation ----

    @Test
    void recordsCashDonation() {
        Donation donation = service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(500));
        assertInstanceOf(CashDonation.class, donation);
        assertTrue(donation.getId() > 0);
        assertTrue(donation.getReceiptNumber().startsWith("RCP-"));
        assertEquals(1, service.findAllDonations().size());
    }

    @Test
    void recordsOnlineDonation() {
        DonationRequest request = new DonationRequest(250, "TX-1001", null, 0, 0, null);
        Donation donation = service.recordDonation(DonationMethod.ONLINE, donor.getId(), typeId, request);
        assertInstanceOf(OnlineDonation.class, donation);
        assertEquals(250, donation.getValue());
    }

    @Test
    void recordsInKindDonation() {
        DonationRequest request = new DonationRequest(0, null, "Blankets", 10, 1500, null);
        Donation donation = service.recordDonation(DonationMethod.IN_KIND, donor.getId(), typeId, request);
        assertInstanceOf(InKindDonation.class, donation);
        assertEquals(1500, donation.getValue());
    }

    // ---- bad input ----

    @Test
    void badInputIsRejectedAndNoObserverIsTold() {
        DonationRequest noQuantity = new DonationRequest(0, null, "Blankets", 0, 100, null);
        DonationRequest noReference = new DonationRequest(100, "", null, 0, 0, null);

        assertThrows(ValidationException.class,
                () -> service.recordDonation(DonationMethod.IN_KIND, donor.getId(), typeId, noQuantity));
        assertThrows(ValidationException.class,
                () -> service.recordDonation(DonationMethod.ONLINE, donor.getId(), typeId, noReference));
        assertThrows(ValidationException.class,
                () -> service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(0)));

        assertEquals(0, observer.calls);
        assertTrue(service.findAllDonations().isEmpty()); // nothing saved
    }

    @Test
    void unknownDonorOrTypeIsRejected() {
        assertThrows(ValidationException.class,
                () -> service.recordDonation(DonationMethod.CASH, 9999, typeId, cash(10)));
        assertThrows(ValidationException.class,
                () -> service.recordDonation(DonationMethod.CASH, donor.getId(), 9999, cash(10)));
        assertEquals(0, observer.calls);
    }

    // ---- observers ----

    @Test
    void attachedObserverIsNotifiedWithTheSavedDonation() {
        Donation donation = service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(100));
        assertEquals(1, observer.calls);
        assertEquals(donation.getId(), observer.last.getId()); // already has its id
    }

    @Test
    void detachedObserverIsNotNotified() {
        service.removeObserver(observer);
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(100));
        assertEquals(0, observer.calls);
        assertFalse(service.isRegistered(observer));
    }

    @Test
    void attachingTwiceNotifiesOnlyOnce() {
        service.registerObserver(observer); // already added in setUp
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(100));
        assertEquals(1, observer.calls);
    }

    @Test
    void aFailingObserverDoesNotStopTheOthers() {
        CountingObserver after = new CountingObserver();
        service.registerObserver(new BrokenObserver());
        service.registerObserver(after);

        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(100));

        assertEquals(1, observer.calls);
        assertEquals(1, after.calls);
        assertEquals(1, service.findAllDonations().size()); // donation is still saved
    }

    // ---- tax statements ----

    @Test
    void taxStatementListsOnlyThisDonorsTaxDeductibleDonationsOfThatYear() {
        int thisYear = LocalDate.now().getYear();
        int foodTypeId = types.findAll().stream().filter(t -> !t.isTaxDeductible()).findFirst().orElseThrow().getId();
        Donor omar = service.registerDonor("Omar Samy", "omar@example.com", "", "", ContactChannel.EMAIL);
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(500));
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId, cash(300));
        service.recordDonation(DonationMethod.CASH, donor.getId(), foodTypeId, cash(1000)); // not tax-deductible
        service.recordDonation(DonationMethod.CASH, omar.getId(), typeId, cash(700));     // another donor
        service.recordDonation(DonationMethod.CASH, donor.getId(), typeId,                // last year
                new DonationRequest(900, null, null, 0, 0, LocalDateTime.of(thisYear - 1, 5, 1, 10, 0)));

        TaxStatement statement = service.buildTaxStatement(donor.getId(), thisYear);

        assertEquals(2, statement.getDonations().size());
        assertEquals(800, statement.getTotalDeductible(), 0.001);
        assertEquals(900, service.buildTaxStatement(donor.getId(), thisYear - 1).getTotalDeductible(), 0.001);
    }

    @Test
    void taxStatementNeedsAnExistingDonorAndAYearThatIsNotInTheFuture() {
        int thisYear = LocalDate.now().getYear();
        assertThrows(ValidationException.class, () -> service.buildTaxStatement(999, thisYear));
        assertThrows(ValidationException.class, () -> service.buildTaxStatement(donor.getId(), thisYear + 1));
        assertThrows(ValidationException.class, () -> service.buildTaxStatement(donor.getId(), 1999));
    }
}
