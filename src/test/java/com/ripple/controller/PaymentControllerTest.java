package com.ripple.controller;

import com.ripple.TestDatabase;
import com.ripple.TestFactories;
import com.ripple.extras.DonationOptions;
import com.ripple.factory.DonationFactory;
import com.ripple.factory.DonationRequest;
import com.ripple.model.ContactChannel;
import com.ripple.model.Donation;
import com.ripple.model.DonationMethod;
import com.ripple.model.OnlineDonation;
import com.ripple.payment.CardGateway;
import com.ripple.payment.CardPaymentAdapter;
import com.ripple.payment.Payment;
import com.ripple.payment.PaymentMethod;
import com.ripple.payment.PaymentStatus;
import com.ripple.payment.WalletGateway;
import com.ripple.payment.WalletPaymentAdapter;
import com.ripple.repository.Database;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.DonationTypeRepository;
import com.ripple.repository.DonorRepository;
import com.ripple.repository.PaymentRepository;
import com.ripple.service.DonationService;
import com.ripple.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests paying for a donation from the controller down to the database. */
class PaymentControllerTest {

    private static final String CARD = "4242424242424242";

    @TempDir
    Path tempDir;

    private Database db;
    private DonationService donations;
    private PaymentController controller;
    private int donorId;
    private int typeId;
    private boolean failSaving;
    private final AtomicInteger charges = new AtomicInteger();
    private final AtomicInteger refunds = new AtomicInteger();

    @BeforeEach
    void setUp() {
        db = TestDatabase.create(tempDir);
        Map<DonationMethod, DonationFactory> factories = TestFactories.all();
        DonationTypeRepository types = new DonationTypeRepository(db);
        DonationRepository donationRepository = new DonationRepository(db, factories) {
            @Override
            public Donation insert(Donation donation) {
                if (failSaving) {
                    throw new IllegalStateException("disk full");
                }
                return super.insert(donation);
            }
        };
        donations = new DonationService(factories, new DonorRepository(db), donationRepository, types);
        CardGateway gateway = new CardGateway() {
            @Override
            public String authorize(String cardNumber, int month, int year, String cvv, long piastres) {
                charges.incrementAndGet();
                return super.authorize(cardNumber, month, year, cvv, piastres);
            }

            @Override
            public boolean reverse(String reference) {
                refunds.incrementAndGet();
                return super.reverse(reference);
            }
        };
        controller = new PaymentController(new PaymentService(
                Map.of(PaymentMethod.CARD, new CardPaymentAdapter(gateway),
                        PaymentMethod.WALLET, new WalletPaymentAdapter(new WalletGateway())),
                new PaymentRepository(db), donations));
        donorId = donations.registerDonor("Mona Ali", "mona@example.com", "", "", ContactChannel.EMAIL).getId();
        typeId = types.findAll().get(0).getId();
    }

    private Result payByCard(String amount, String number, String honoree, boolean anonymous) {
        return controller.payOnline(donorId, typeId, amount, PaymentMethod.CARD, number, "12/99", "987",
                false, honoree, anonymous);
    }

    @Test
    void anApprovedCardPaymentRecordsTheDonationWithItsReference() {
        Result result = payByCard("250.50", CARD, "", false);

        assertTrue(result.success(), result.message());
        Payment payment = controller.listPayments().get(0);
        Donation donation = donations.findAllDonations().get(0);
        assertEquals(PaymentStatus.PAID, payment.status());
        assertEquals(250.50, payment.amount());
        assertEquals("**** 4242", payment.maskedAccount());
        assertEquals(donation.getReceiptNumber(), payment.receiptNumber());
        assertEquals(((OnlineDonation) donation).getTransactionReference(), payment.reference());
    }

    @Test
    void aWalletPaymentWorksToo() {
        Result result = controller.payOnline(donorId, typeId, "100", PaymentMethod.WALLET, "01012345678", "",
                "123456", false, "", false);

        assertTrue(result.success(), result.message());
        assertEquals("Mobile wallet", controller.listPayments().get(0).paidWith());
        assertEquals(1, donations.findAllDonations().size());
    }

    @Test
    void aDeclinedPaymentIsListedButRecordsNoDonation() {
        Result result = payByCard("100", CardGateway.DECLINED_CARD, "", false);

        assertFalse(result.success());
        assertTrue(result.message().startsWith("Payment declined: not enough money"), result.message());
        assertEquals(PaymentStatus.DECLINED, controller.listPayments().get(0).status());
        assertTrue(donations.findAllDonations().isEmpty());
    }

    @Test
    void nobodyIsChargedWhenTheFormIsWrong() {
        assertFalse(payByCard("0", CARD, "", false).success());
        assertFalse(payByCard("10.005", CARD, "", false).success());
        assertFalse(payByCard("100", "4242424242424241", "", false).success());
        assertFalse(payByCard("100", CARD, "x", false).success()); // honoree too short
        assertFalse(controller.payOnline(0, typeId, "100", PaymentMethod.CARD, CARD, "12/99", "987",
                false, "", false).success());
        assertFalse(controller.payOnline(donorId, typeId, "100", null, CARD, "12/99", "987",
                false, "", false).success());

        assertEquals(0, charges.get());
        assertTrue(controller.listPayments().isEmpty());
    }

    @Test
    void thePaymentIsRefundedWhenTheDonationCannotBeSaved() {
        failSaving = true;

        Result result = payByCard("100", CARD, "", false);

        assertFalse(result.success());
        assertEquals(1, refunds.get());
        assertEquals(PaymentStatus.REFUNDED, controller.listPayments().get(0).status());
        assertTrue(donations.findAllDonations().isEmpty());
    }

    @Test
    void theMoneyIsGivenBackWhenThePaymentCannotBeSaved() throws Exception {
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP TABLE payments");
        }

        assertFalse(payByCard("100", CARD, "", false).success());

        assertEquals(1, refunds.get());
        assertTrue(donations.findAllDonations().isEmpty());
    }

    @Test
    void anAnonymousDonorIsHiddenInTheHistory() {
        assertTrue(payByCard("100", CARD, "", true).success());

        assertEquals("Anonymous donor", controller.listPayments().get(0).donorName());
    }

    @Test
    void cashAndChequesAreListedButInKindIsNot() {
        donations.recordDonation(DonationMethod.CASH, donorId, typeId,
                new DonationRequest(500, null, null, 0, 0, null));
        donations.recordDonation(DonationMethod.CHEQUE, donorId, typeId,
                new DonationRequest(800, "000123", null, 0, 0, null), new DonationOptions(true, "", true));
        donations.recordDonation(DonationMethod.IN_KIND, donorId, typeId,
                new DonationRequest(0, null, "Blankets", 20, 4000, null));
        // recorded before the payment module, with a typed reference
        donations.recordDonation(DonationMethod.ONLINE, donorId, typeId,
                new DonationRequest(300, "TX-1001", null, 0, 0, null));
        assertTrue(payByCard("100", CARD, "", false).success());

        List<Payment> payments = controller.listPayments();

        assertEquals(List.of("Card", "Online", "Cheque", "Cash"), payments.stream().map(Payment::paidWith).toList());
        Payment cheque = payments.get(2);
        assertEquals("000123", cheque.reference()); // also when the donation has extras
        assertEquals("Anonymous donor", cheque.donorName());
        assertEquals(PaymentStatus.PAID, cheque.status());
        assertFalse(cheque.receiptNumber().isEmpty());
    }

    @Test
    void theFullCardNumberAndCvvAreNeverSaved() throws Exception {
        assertTrue(payByCard("100", CARD, "", false).success());

        try (Connection c = db.getConnection(); Statement s = c.createStatement();
             ResultSet row = s.executeQuery("SELECT * FROM payments")) {
            assertTrue(row.next());
            for (int i = 1; i <= row.getMetaData().getColumnCount(); i++) {
                String value = String.valueOf(row.getObject(i));
                assertFalse(value.contains(CARD) || value.equals("987") || value.equals("12/99"), value);
            }
        }
        assertFalse(Files.readString(Path.of("logs", "ripple.log")).contains(CARD));
    }
}
