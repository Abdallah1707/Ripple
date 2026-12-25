package com.ripple.view;

import com.ripple.controller.DonationController;
import com.ripple.controller.LookupController;
import com.ripple.controller.PaymentController;
import com.ripple.controller.Result;
import com.ripple.model.ContactChannel;
import com.ripple.model.Donation;
import com.ripple.model.DonationMethod;
import com.ripple.model.DonationType;
import com.ripple.model.Donor;
import com.ripple.payment.PaymentMethod;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * The Donations screen with three tabs: Donations, Donors and Payments.
 * An online donation is paid first, through the PaymentController.
 * The notify checkbox adds or removes the donor notification observer.
 */
public class DonationsPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DonationController donationController;
    private final PaymentController paymentController;
    private final PaymentsPanel paymentsPanel;
    private final LookupController lookupController;
    private final StatusBar statusBar;

    // donors tab
    private final JTextField donorNameField = new JTextField(18);
    private final JTextField donorEmailField = new JTextField(18);
    private final JTextField donorPhoneField = new JTextField(14);
    private final JTextField donorSocialField = new JTextField(14);
    private final JComboBox<ContactChannel> channelBox = new JComboBox<>(ContactChannel.values());
    private final DefaultTableModel donorTableModel;
    private final JTable donorTable;
    /** Donors in the same order as the table. */
    private List<Donor> donors = List.of();

    // donations tab
    private final JComboBox<Donor> donorBox = new JComboBox<>();
    private final JComboBox<DonationType> typeBox = new JComboBox<>();
    private final JComboBox<DonationMethod> methodBox = new JComboBox<>(DonationMethod.values());
    private final JTextField amountField = new JTextField(12);
    private final JTextField referenceField = new JTextField(12);
    private final JComboBox<PaymentMethod> payWithBox = new JComboBox<>(PaymentMethod.values());
    private final JTextField accountField = new JTextField(12);
    private final JTextField expiryField = new JTextField(12);
    private final JPasswordField codeField = new JPasswordField(12);
    private final JTextField itemField = new JTextField(12);
    private final JTextField quantityField = new JTextField(12);
    private final JTextField valueField = new JTextField(12);
    private final JLabel donorEmailLabel = new JLabel();
    private final JLabel donorPhoneLabel = new JLabel();
    private final JLabel donorSocialLabel = new JLabel();
    private final JLabel amountLabel = new JLabel("Amount (EGP) *");
    private final JLabel referenceLabel = new JLabel("Cheque no. *");
    private final JLabel payWithLabel = new JLabel("Pay with *");
    private final JLabel accountLabel = new JLabel();
    private final JLabel expiryLabel = new JLabel("Expiry (MM/YY) *");
    private final JLabel codeLabel = new JLabel();
    private final JLabel simulatedLabel = new JLabel();
    private final JLabel itemLabel = new JLabel("Item *");
    private final JLabel quantityLabel = new JLabel("Quantity *");
    private final JLabel valueLabel = new JLabel("Estimated value (EGP) *");
    // extras, each one becomes a decorator
    private final JCheckBox urgentCheckBox = new JCheckBox("Urgent need");
    private final JCheckBox anonymousCheckBox = new JCheckBox("Anonymous (hide the donor's name in lists)");
    private final JTextField honoreeField = new JTextField(12);

    private final JButton recordButton = FormHelper.button("Record donation",
            "Save this donation; its receipt is created automatically", this::recordDonation);
    private final JCheckBox notifyCheckBox = new JCheckBox("Notify donors on new donation");
    private final JButton viewReceiptButton = new JButton("View receipt");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Donation> currentDonations = List.of();

    /** Builds the screen. */
    public DonationsPanel(DonationController donationController, PaymentController paymentController,
                          LookupController lookupController, StatusBar statusBar) {
        super(new BorderLayout());
        this.donationController = donationController;
        this.paymentController = paymentController;
        this.paymentsPanel = new PaymentsPanel(paymentController);
        this.lookupController = lookupController;
        this.statusBar = statusBar;

        tableModel = new DefaultTableModel(
                new String[]{"Receipt no.", "Date", "Donor", "Type", "Method", "Value", "Extras"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        donorTableModel = new DefaultTableModel(new String[]{"Name", "Email", "Phone", "Social handle", "Preferred channel"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // edit in the form, not the table
            }
        };
        donorTable = new JTable(donorTableModel);
        donorTable.setRowHeight(24);
        donorTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        donorTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillDonorFormFromSelection();
            }
        });
        FormHelper.onDoubleClick(donorTable, donorNameField::requestFocusInWindow); // edit the row in the form
        FormHelper.onDoubleClick(table, this::viewReceipt);

        FormHelper.placeholder(donorNameField, "Full name");
        FormHelper.placeholder(donorEmailField, "name@example.com");
        FormHelper.placeholder(donorPhoneField, "01012345678");
        FormHelper.placeholder(donorSocialField, "@handle");
        FormHelper.placeholder(amountField, "e.g. 500");
        FormHelper.placeholder(referenceField, "e.g. 000123");
        FormHelper.placeholder(expiryField, "e.g. 08/29");
        FormHelper.placeholder(itemField, "e.g. Blankets");
        FormHelper.placeholder(quantityField, "e.g. 20");
        FormHelper.placeholder(valueField, "e.g. 4000");
        FormHelper.placeholder(honoreeField, "optional, e.g. Hana Ali");
        honoreeField.setToolTipText("Fill in to make this donation a gift in honor of someone");
        urgentCheckBox.setToolTipText("Urgent donations are listed first");
        donorPhoneField.setToolTipText("Exactly 11 digits; required if the donor prefers SMS");
        donorEmailField.setToolTipText("Required if the donor prefers Email");
        donorSocialField.setToolTipText("Starts with @; required if the donor prefers Social");
        FormHelper.onEnter(this::onSaveDonor, donorNameField, donorEmailField, donorPhoneField, donorSocialField);
        FormHelper.onEnter(this::recordDonation, amountField, referenceField, accountField, expiryField, codeField,
                itemField, quantityField, valueField, honoreeField);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Donations", buildDonationsTab());
        tabs.addTab("Donors", buildDonorsTab());
        tabs.addTab("Payments", paymentsPanel);
        add(tabs, BorderLayout.CENTER);

        methodBox.addActionListener(e -> showFieldsForMethod());
        payWithBox.addActionListener(e -> {
            clearPaymentFields(); // a card number is not a wallet number
            showFieldsForMethod();
        });
        showFieldsForMethod();
    }

    // ---- donations tab ----

    private JPanel buildDonationsTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tab.add(buildDonationForm(), BorderLayout.NORTH);
        tab.add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);

        // on by default
        notifyCheckBox.setSelected(donationController.isDonorNotificationsEnabled());
        notifyCheckBox.addActionListener(e -> {
            boolean enabled = notifyCheckBox.isSelected();
            donationController.setDonorNotifications(enabled);
            statusBar.showResult(Result.ok(enabled
                    ? "Donors will be notified about new donations"
                    : "Donor notifications are turned off"));
        });
        viewReceiptButton.setToolTipText("Show the receipt of the selected donation (or double-click a row)");
        viewReceiptButton.addActionListener(e -> viewReceipt());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(notifyCheckBox, BorderLayout.WEST);
        bottom.add(viewReceiptButton, BorderLayout.EAST);
        tab.add(bottom, BorderLayout.SOUTH);
        return tab;
    }

    /** Form for recording a donation. Only shows fields for the chosen method. */
    private JPanel buildDonationForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Record donation (* required)"));
        addRow(form, 0, new JLabel("Donor *"), donorBox);
        addRow(form, 1, new JLabel("Donation type *"), typeBox);
        addRow(form, 2, new JLabel("Method *"), methodBox);
        addRow(form, 3, amountLabel, amountField);
        addRow(form, 4, referenceLabel, referenceField);
        addRow(form, 5, payWithLabel, payWithBox);
        addRow(form, 6, accountLabel, accountField);
        addRow(form, 7, expiryLabel, expiryField);
        addRow(form, 8, codeLabel, codeField);
        addRow(form, 9, itemLabel, itemField);
        addRow(form, 10, quantityLabel, quantityField);
        addRow(form, 11, valueLabel, valueField);
        addRow(form, 12, new JLabel("In honor of"), honoreeField);
        addRow(form, 13, new JLabel("Extras"), urgentCheckBox);
        addRow(form, 14, new JLabel(), anonymousCheckBox);
        addRow(form, 15, new JLabel(), recordButton);
        simulatedLabel.setForeground(new Color(180, 90, 0));
        addRow(form, 16, new JLabel(), simulatedLabel);
        return form;
    }

    /** Shows only the fields the chosen method needs. */
    private void showFieldsForMethod() {
        DonationMethod method = (DonationMethod) methodBox.getSelectedItem();
        boolean cash = method == DonationMethod.CASH;
        boolean online = method == DonationMethod.ONLINE;
        boolean inKind = method == DonationMethod.IN_KIND;
        boolean cheque = method == DonationMethod.CHEQUE;
        setVisible(cash || online || cheque, amountLabel, amountField);
        setVisible(cheque, referenceLabel, referenceField);
        // card and wallet share the number and code fields
        boolean card = payWithBox.getSelectedItem() == PaymentMethod.CARD;
        accountLabel.setText(card ? "Card number *" : "Wallet number *");
        FormHelper.placeholder(accountField, card ? "e.g. 4242 4242 4242 4242" : "e.g. 01012345678");
        codeLabel.setText(card ? "CVV *" : "One-time code *");
        FormHelper.placeholder(codeField, card ? "3 digits" : "6 digits");
        simulatedLabel.setText(card
                ? "Simulated, no real money is taken. Use test card 4242 4242 4242 4242, not a real one."
                : "Simulated, no real money is taken. Any 6-digit code works except 000000.");
        setVisible(online, payWithLabel, payWithBox, accountLabel, accountField, codeLabel, codeField,
                simulatedLabel);
        setVisible(online && card, expiryLabel, expiryField);
        recordButton.setText(online ? "Pay and record donation" : "Record donation");
        setVisible(inKind, itemLabel, itemField, quantityLabel, quantityField, valueLabel, valueField);
        revalidate();
        repaint();
    }

    private void setVisible(boolean visible, JComponent... components) {
        for (JComponent component : components) {
            component.setVisible(visible);
        }
    }

    private void recordDonation() {
        Donor donor = (Donor) donorBox.getSelectedItem();
        DonationType type = (DonationType) typeBox.getSelectedItem();
        DonationMethod method = (DonationMethod) methodBox.getSelectedItem();
        int donorId = donor == null ? 0 : donor.getId();
        int typeId = type == null ? 0 : type.getId();
        Result result;
        if (method == DonationMethod.ONLINE) { // take the money first
            result = paymentController.payOnline(donorId, typeId, amountField.getText(),
                    (PaymentMethod) payWithBox.getSelectedItem(), accountField.getText(), expiryField.getText(),
                    new String(codeField.getPassword()),
                    urgentCheckBox.isSelected(), honoreeField.getText(), anonymousCheckBox.isSelected());
            codeField.setText(""); // typed again for every try
            paymentsPanel.refresh(); // declined payments are listed too
        } else {
            result = donationController.recordDonation(donorId, typeId, method == null ? null : method.name(),
                    amountField.getText(), referenceField.getText(),
                    itemField.getText(), quantityField.getText(), valueField.getText(),
                    urgentCheckBox.isSelected(), honoreeField.getText(), anonymousCheckBox.isSelected());
        }
        statusBar.showResult(result);
        if (result.success()) {
            amountField.setText("");
            referenceField.setText("");
            clearPaymentFields();
            itemField.setText("");
            quantityField.setText("");
            valueField.setText("");
            honoreeField.setText("");
            urgentCheckBox.setSelected(false);
            anonymousCheckBox.setSelected(false);
            refresh();
        }
    }

    private void clearPaymentFields() {
        accountField.setText("");
        expiryField.setText("");
        codeField.setText("");
    }

    /** Shows the selected donation's receipt in a popup. */
    private void viewReceipt() {
        int row = FormHelper.selectedModelRow(table); // works with sorting and filtering
        if (row < 0 || row >= currentDonations.size()) {
            statusBar.showResult(Result.fail("Select a donation first"));
            return;
        }
        Donation donation = currentDonations.get(row);
        String receipt = donationController.getReceipt(donation.getId());
        JOptionPane.showMessageDialog(this, receipt, "Receipt " + donation.getReceiptNumber(),
                JOptionPane.PLAIN_MESSAGE);
    }

    // ---- donors tab ----

    private JPanel buildDonorsTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tab.add(FormHelper.tableWithSearch(donorTable), BorderLayout.CENTER);
        tab.add(buildDonorForm(), BorderLayout.SOUTH);
        return tab;
    }

    /** Form for adding or editing a donor. */
    private JPanel buildDonorForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Add or edit a donor (* required)"));
        addRow(form, 0, new JLabel("Name *"), donorNameField);
        addRow(form, 1, donorEmailLabel, donorEmailField);
        addRow(form, 2, donorPhoneLabel, donorPhoneField);
        addRow(form, 3, donorSocialLabel, donorSocialField);
        addRow(form, 4, new JLabel("Preferred channel *"), channelBox);
        channelBox.addActionListener(e -> showRequiredContact());
        showRequiredContact();

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(FormHelper.button("Add", "Save the form as a new donor", this::onAddDonor));
        buttons.add(FormHelper.button("Update", "Save the form over the selected donor", this::onUpdateDonor));
        buttons.add(FormHelper.button("Delete", "Delete the selected donor (not possible once they have donations)",
                this::onDeleteDonor));
        buttons.add(FormHelper.button("Clear", "Empty the form and unselect the row", this::clearDonorForm));
        buttons.add(FormHelper.button("Tax statement",
                "Show the selected donor's tax-deductible donations for one year", this::showTaxStatement));
        addRow(form, 5, new JLabel(), buttons);
        return form;
    }

    /** Puts the star on the contact field the preferred channel needs. */
    private void showRequiredContact() {
        ContactChannel channel = (ContactChannel) channelBox.getSelectedItem();
        boolean phone = channel == ContactChannel.SMS || channel == ContactChannel.WHATSAPP;
        donorEmailLabel.setText(channel == ContactChannel.EMAIL ? "Email *" : "Email");
        donorPhoneLabel.setText(phone ? "Phone *" : "Phone");
        donorSocialLabel.setText(channel == ContactChannel.SOCIAL ? "Social handle *" : "Social handle");
    }

    /** Updates the selected donor, or adds a new one if nothing is selected. */
    private void onSaveDonor() {
        if (selectedDonor() == null) {
            onAddDonor();
        } else {
            onUpdateDonor();
        }
    }

    private void onAddDonor() {
        showDonorResult(donationController.saveDonor(null, donorNameField.getText(), donorEmailField.getText(),
                donorPhoneField.getText(), donorSocialField.getText(), selectedChannelName()));
    }

    private void onUpdateDonor() {
        Donor selected = selectedDonor();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a donor to update first."));
            return;
        }
        showDonorResult(donationController.saveDonor(selected.getId(), donorNameField.getText(),
                donorEmailField.getText(), donorPhoneField.getText(), donorSocialField.getText(),
                selectedChannelName()));
    }

    private void onDeleteDonor() {
        Donor selected = selectedDonor();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a donor to delete first."));
            return;
        }
        if (FormHelper.confirmDelete(this, "Delete donor '" + selected.getName() + "'?")) {
            showDonorResult(donationController.deleteDonor(selected.getId()));
        }
    }

    /** Shows the result. If it worked, clears the form and reloads. */
    private void showDonorResult(Result result) {
        statusBar.showResult(result);
        if (result.success()) {
            clearDonorForm();
            refresh(); // reloads the donor table and combo box
        }
    }

    /** Asks for a year and shows the selected donor's tax statement. */
    private void showTaxStatement() {
        Donor donor = selectedDonor();
        if (donor == null) {
            statusBar.showResult(Result.fail("Select a donor first"));
            return;
        }
        Object year = JOptionPane.showInputDialog(this, "Tax statement for which year?", "Tax statement",
                JOptionPane.QUESTION_MESSAGE, null, null, String.valueOf(LocalDate.now().getYear()));
        if (year == null) {
            return; // cancelled
        }
        Result result = donationController.getTaxStatement(donor.getId(), year.toString());
        if (result.success()) {
            JOptionPane.showMessageDialog(this, result.message(), "Tax statement – " + donor.getName(),
                    JOptionPane.PLAIN_MESSAGE);
        } else {
            statusBar.showResult(result);
        }
    }

    private String selectedChannelName() {
        ContactChannel channel = (ContactChannel) channelBox.getSelectedItem();
        return channel == null ? null : channel.name();
    }

    private Donor selectedDonor() {
        int row = FormHelper.selectedModelRow(donorTable); // works with sorting and filtering
        return row < 0 || row >= donors.size() ? null : donors.get(row);
    }

    private void fillDonorFormFromSelection() {
        Donor selected = selectedDonor();
        if (selected == null) {
            return;
        }
        donorNameField.setText(selected.getName());
        donorEmailField.setText(selected.getEmail());
        donorPhoneField.setText(selected.getPhone());
        donorSocialField.setText(selected.getSocialHandle());
        channelBox.setSelectedItem(selected.getPreferredChannel());
    }

    private void clearDonorForm() {
        donorTable.clearSelection();
        donorNameField.setText("");
        donorEmailField.setText("");
        donorPhoneField.setText("");
        donorSocialField.setText("");
        channelBox.setSelectedIndex(0);
    }

    // ---- shared ----

    /** Adds a label and field row. */
    private void addRow(JPanel form, int row, JLabel label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        form.add(label, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
    }

    /** Reloads donors, donation types and donations. */
    @Override
    public void refresh() {
        Donor selectedDonor = (Donor) donorBox.getSelectedItem();
        DonationType selectedType = (DonationType) typeBox.getSelectedItem();

        donors = donationController.listDonors();
        donorTableModel.setRowCount(0);
        donorBox.removeAllItems();
        for (Donor donor : donors) {
            donorTableModel.addRow(new Object[]{donor.getName(), donor.getEmail(), donor.getPhone(),
                    donor.getSocialHandle(), donor.getPreferredChannel()});
            donorBox.addItem(donor);
            if (selectedDonor != null && donor.getId() == selectedDonor.getId()) {
                donorBox.setSelectedItem(donor); // keep the old selection
            }
        }
        typeBox.removeAllItems();
        for (DonationType type : lookupController.listDonationTypes()) {
            typeBox.addItem(type);
            if (selectedType != null && type.getId() == selectedType.getId()) {
                typeBox.setSelectedItem(type);
            }
        }

        tableModel.setRowCount(0);
        currentDonations = donationController.listDonations();
        for (Donation donation : currentDonations) {
            tableModel.addRow(new Object[]{
                    donation.getReceiptNumber(),
                    donation.getCreatedAt().format(DATE_FORMAT),
                    donation.getDonorDisplayName(), // hidden if anonymous
                    donation.getDonationType().getName(),
                    donation.getMethod().getLabel(),
                    String.format(Locale.US, "EGP %,.2f", donation.getValue()),
                    String.join(", ", donation.getOptions())});
        }
        notifyCheckBox.setSelected(donationController.isDonorNotificationsEnabled());
        paymentsPanel.refresh();
    }
}
