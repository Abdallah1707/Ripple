package com.ripple.controller;

import com.ripple.TestDatabase;
import com.ripple.command.CommandHistory;
import com.ripple.model.Distribution;
import com.ripple.repository.BeneficiaryRepository;
import com.ripple.repository.Database;
import com.ripple.repository.DistributionRepository;
import com.ripple.service.DistributionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the distribution commands and their database changes through the controller. */
class DistributionControllerTest {

    @TempDir
    Path tempDir;

    private BeneficiaryController beneficiaries;
    private DistributionController controller;
    private int beneficiaryId;

    @BeforeEach
    void setUp() {
        Database database = TestDatabase.create(tempDir);
        BeneficiaryRepository beneficiaryRepository = new BeneficiaryRepository(database);
        beneficiaries = new BeneficiaryController(beneficiaryRepository);
        controller = new DistributionController(
                new DistributionService(new DistributionRepository(database), beneficiaryRepository),
                new CommandHistory());
        assertTrue(beneficiaries.saveBeneficiary(null, "Hoda Mahmoud", "", "01098765432", "", "").success());
        beneficiaryId = beneficiaries.listBeneficiaries().getFirst().getId();
    }

    @Test
    void recordRemoveUndoAndRedoKeepTheOriginalRow() {
        assertTrue(record("Food parcel").success());
        Distribution original = controller.listDistributions().getFirst();

        assertTrue(controller.undo().success());
        assertTrue(controller.listDistributions().isEmpty());
        assertTrue(controller.redo().success());
        assertEquals(List.of(original), controller.listDistributions());

        assertTrue(controller.removeDistribution(original.id()).success());
        assertTrue(controller.listDistributions().isEmpty());
        assertTrue(controller.undo().success());
        assertEquals(List.of(original), controller.listDistributions());

        assertTrue(controller.undo().success());
        assertTrue(controller.listDistributions().isEmpty());
        assertTrue(controller.redo().success());
        assertTrue(controller.redo().success());
        assertTrue(controller.listDistributions().isEmpty());
    }

    @Test
    void onlySuccessfulNewCommandsClearRedo() {
        assertTrue(record("Food parcel").success());
        assertTrue(controller.undo().success());

        assertFalse(controller.removeDistribution(999).success());
        assertFalse(controller.canUndo());
        assertTrue(controller.canRedo());

        assertTrue(record("School supplies").success());
        assertFalse(controller.canRedo());
        assertEquals("School supplies", controller.listDistributions().getFirst().item());
    }

    @Test
    void emptyHistoryLeavesTheDatabaseAlone() {
        assertFalse(controller.canUndo());
        assertFalse(controller.canRedo());
        assertEquals("Nothing to undo.", controller.undo().message());
        assertEquals("Nothing to redo.", controller.redo().message());
        assertTrue(controller.listDistributions().isEmpty());
    }

    @Test
    void invalidInputSavesNothing() {
        String date = LocalDate.now().toString();
        assertFalse(controller.recordDistribution(999, "Food", "2", "20", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, " ", "2", "20", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "0", "20", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "1.5", "20", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "2", "-1", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "2", "NaN", date, "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "2", "20", "yesterday", "").success());
        assertFalse(controller.recordDistribution(beneficiaryId, "Food", "2", "20",
                LocalDate.now().plusDays(1).toString(), "").success());

        assertTrue(controller.listDistributions().isEmpty());
        assertFalse(controller.canUndo());
    }

    @Test
    void savedOutcomeSurvivesReopeningAndProtectsTheBeneficiary() {
        assertTrue(record("Food parcel").success());
        DistributionRepository reopened =
                new DistributionRepository(new Database(tempDir.resolve("test.db").toString()));
        Distribution saved = reopened.findAll().getFirst();
        assertEquals("Family fed for a month", saved.outcome());

        Result deletion = beneficiaries.deleteBeneficiary(beneficiaryId);
        assertFalse(deletion.success());
        assertEquals("This beneficiary cannot be deleted while they have distributions.", deletion.message());
        assertEquals(List.of(saved), reopened.findAll());
        assertTrue(controller.removeDistribution(saved.id()).success());
        assertTrue(beneficiaries.deleteBeneficiary(beneficiaryId).success());

        assertFalse(controller.undo().success());
        assertTrue(controller.canUndo());
        assertFalse(controller.canRedo());
        assertTrue(reopened.findAll().isEmpty());
    }

    private Result record(String item) {
        return controller.recordDistribution(beneficiaryId, item, "2", "0", LocalDate.now().toString(),
                "Family fed for a month");
    }
}
