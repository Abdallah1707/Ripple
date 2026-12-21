package com.ripple.view;

import com.ripple.controller.LookupController;
import com.ripple.controller.LookupKind;
import com.ripple.controller.Result;
import com.ripple.model.DonationType;
import com.ripple.model.LookupEntry;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/**
 * One lookup table with its form and buttons. Used for both lookup tables.
 * The tax column and checkbox only show for donation types.
 */
public class LookupTablePanel extends JPanel implements Refreshable {

    private final LookupController controller;
    private final LookupKind kind;
    private final StatusBar statusBar;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField nameField = new JTextField(20);
    private final JTextField descriptionField = new JTextField(30);
    private final JCheckBox taxCheckBox = new JCheckBox("Tax deductible");
    /** Entries in the same order as the table. */
    private List<LookupEntry> entries = new ArrayList<>();

    /** Builds the panel. */
    public LookupTablePanel(LookupController controller, LookupKind kind, StatusBar statusBar) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.kind = kind;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] columns = kind.hasTaxFlag()
                ? new String[]{"Name", "Description", "Tax deductible"}
                : new String[]{"Name", "Description"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // edit in the form, not the table
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });
        FormHelper.onDoubleClick(table, nameField::requestFocusInWindow); // edit the row in the form

        FormHelper.placeholder(nameField, "2-50 characters");
        FormHelper.placeholder(descriptionField, "Optional");
        nameField.setToolTipText("2-50 characters; two entries cannot have the same name");
        FormHelper.onEnter(this::onSave, nameField, descriptionField);

        add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        entries = controller.list(kind);
        tableModel.setRowCount(0);
        for (LookupEntry entry : entries) {
            if (entry instanceof DonationType type) {
                tableModel.addRow(new Object[]{type.getName(), type.getDescription(),
                        type.isTaxDeductible() ? "Yes" : "No"});
            } else {
                tableModel.addRow(new Object[]{entry.getName(), entry.getDescription()});
            }
        }
        clearForm();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Add or edit (* required)"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Name: *"), c);
        // both fields stretch, so neither shrinks in a small window
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(nameField, c);
        c.gridx = 2;
        c.weightx = 0;
        form.add(new JLabel("Description:"), c);
        c.gridx = 3;
        c.weightx = 1;
        form.add(descriptionField, c);
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        if (kind.hasTaxFlag()) {
            c.gridx = 4;
            form.add(taxCheckBox, c);
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(FormHelper.button("Add", "Save the form as a new entry", this::onAdd));
        buttons.add(FormHelper.button("Update", "Save the form over the selected row", this::onUpdate));
        buttons.add(FormHelper.button("Delete", "Delete the selected row", this::onDelete));
        buttons.add(FormHelper.button("Clear", "Empty the form and unselect the row", this::clearForm));
        c.gridx = 0;
        c.gridy = 1;
        c.gridwidth = 5;
        form.add(buttons, c);
        return form;
    }

    /** Updates the selected row, or adds a new one if nothing is selected. */
    private void onSave() {
        if (selectedEntry() == null) {
            onAdd();
        } else {
            onUpdate();
        }
    }

    private void onAdd() {
        Result result = controller.save(kind, null, nameField.getText(), descriptionField.getText(),
                taxCheckBox.isSelected());
        showAndRefresh(result);
    }

    private void onUpdate() {
        LookupEntry selected = selectedEntry();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a row to update first."));
            return;
        }
        Result result = controller.save(kind, selected.getId(), nameField.getText(), descriptionField.getText(),
                taxCheckBox.isSelected());
        showAndRefresh(result);
    }

    private void onDelete() {
        LookupEntry selected = selectedEntry();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a row to delete first."));
            return;
        }
        if (FormHelper.confirmDelete(this, "Delete '" + selected.getName() + "'?")) {
            showAndRefresh(controller.delete(kind, selected.getId()));
        }
    }

    /** Shows the result and reloads the table if it worked. */
    private void showAndRefresh(Result result) {
        statusBar.showResult(result);
        if (result.success()) {
            refresh();
        }
    }

    private LookupEntry selectedEntry() {
        int row = FormHelper.selectedModelRow(table); // works with sorting and filtering
        return row < 0 ? null : entries.get(row);
    }

    private void fillFormFromSelection() {
        LookupEntry selected = selectedEntry();
        if (selected == null) {
            return;
        }
        nameField.setText(selected.getName());
        descriptionField.setText(selected.getDescription());
        taxCheckBox.setSelected(selected instanceof DonationType type && type.isTaxDeductible());
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        descriptionField.setText("");
        taxCheckBox.setSelected(false);
    }
}
