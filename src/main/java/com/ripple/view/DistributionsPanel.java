package com.ripple.view;

import com.ripple.controller.BeneficiaryController;
import com.ripple.controller.DistributionController;
import com.ripple.controller.Result;
import com.ripple.model.Beneficiary;
import com.ripple.model.Distribution;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Beneficiaries tab for recording distributions and undoing changes. */
public class DistributionsPanel extends JPanel implements Refreshable {

    private final BeneficiaryController beneficiaryController;
    private final DistributionController controller;
    private final StatusBar statusBar;
    private final JComboBox<String> beneficiaryBox = new JComboBox<>();
    private final JTextField itemField = new JTextField();
    private final JTextField quantityField = new JTextField();
    private final JTextField valueField = new JTextField();
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JTextField outcomeField = new JTextField();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Beneficiary", "Item", "Quantity", "Estimated value", "Date", "Outcome"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton undoButton;
    private final JButton redoButton;
    private List<Beneficiary> beneficiaries = List.of();
    private List<Distribution> distributions = List.of();

    public DistributionsPanel(BeneficiaryController beneficiaryController, DistributionController controller,
                              StatusBar statusBar) {
        super(new BorderLayout(0, 8));
        this.beneficiaryController = beneficiaryController;
        this.controller = controller;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);

        JPanel fields = new JPanel(new GridLayout(0, 2, 6, 4));
        fields.add(new JLabel("Beneficiary: *"));
        fields.add(beneficiaryBox);
        fields.add(new JLabel("Item: *"));
        fields.add(itemField);
        fields.add(new JLabel("Quantity: *"));
        fields.add(quantityField);
        fields.add(new JLabel("Estimated value: *"));
        fields.add(valueField);
        fields.add(new JLabel("Date (YYYY-MM-DD): *"));
        fields.add(dateField);
        fields.add(new JLabel("Outcome:"));
        fields.add(outcomeField);
        FormHelper.placeholder(outcomeField, "e.g. Family fed for a month");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(FormHelper.button("Record", "Save a new distribution", this::record));
        buttons.add(FormHelper.button("Remove", "Remove the selected distribution", this::remove));
        undoButton = FormHelper.button("Undo", "Undo the last change", () -> showResult(controller.undo()));
        redoButton = FormHelper.button("Redo", "Redo the last undone change", () -> showResult(controller.redo()));
        buttons.add(undoButton);
        buttons.add(redoButton);

        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setBorder(BorderFactory.createTitledBorder("Record a distribution (* required)"));
        form.add(fields, BorderLayout.CENTER);
        form.add(buttons, BorderLayout.SOUTH);
        add(form, BorderLayout.SOUTH);
        updateHistoryButtons();
    }

    @Override
    public void refresh() {
        Object selected = beneficiaryBox.getSelectedItem();
        beneficiaries = beneficiaryController.listBeneficiaries();
        beneficiaryBox.removeAllItems();
        for (Beneficiary beneficiary : beneficiaries) {
            beneficiaryBox.addItem(beneficiary.getName() + " (#" + beneficiary.getId() + ")");
        }
        beneficiaryBox.setSelectedIndex(-1);
        beneficiaryBox.setSelectedItem(selected);
        refreshTable();
        updateHistoryButtons();
    }

    private void refreshTable() {
        Map<Integer, String> names = new HashMap<>();
        for (Beneficiary beneficiary : beneficiaries) {
            names.put(beneficiary.getId(), beneficiary.getName());
        }
        distributions = controller.listDistributions();
        tableModel.setRowCount(0);
        for (Distribution distribution : distributions) {
            tableModel.addRow(new Object[]{names.get(distribution.beneficiaryId()), distribution.item(),
                    distribution.quantity(), distribution.estimatedValue(), distribution.distributedOn(),
                    distribution.outcome()});
        }
    }

    private void record() {
        int selected = beneficiaryBox.getSelectedIndex();
        if (selected < 0) {
            statusBar.showResult(Result.fail("Choose a beneficiary first."));
            return;
        }
        int beneficiaryId = beneficiaries.get(selected).getId();
        Result result = controller.recordDistribution(beneficiaryId, itemField.getText(), quantityField.getText(),
                valueField.getText(), dateField.getText(), outcomeField.getText());
        showResult(result);
        if (result.success()) {
            itemField.setText("");
            quantityField.setText("");
            valueField.setText("");
            outcomeField.setText("");
        }
    }

    private void remove() {
        int row = FormHelper.selectedModelRow(table);
        if (row < 0) {
            statusBar.showResult(Result.fail("Select a distribution to remove first."));
            return;
        }
        showResult(controller.removeDistribution(distributions.get(row).id()));
    }

    private void showResult(Result result) {
        statusBar.showResult(result);
        if (result.success()) {
            refreshTable();
        }
        updateHistoryButtons();
    }

    private void updateHistoryButtons() {
        undoButton.setEnabled(controller.canUndo());
        redoButton.setEnabled(controller.canRedo());
    }
}
