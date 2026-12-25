package com.ripple.view;

import com.ripple.controller.PaymentController;
import com.ripple.payment.Payment;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The Payments tab: all money received (card, wallet, cash and cheque), and declined payments. */
public class PaymentsPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PaymentController controller;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Date", "Donor", "Paid with", "Account", "Amount", "Status", "Reference", "Receipt no.",
                    "Note"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    /** Builds the tab. */
    public PaymentsPanel(PaymentController controller) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);
        add(new JLabel("Card and wallet payments are simulated, and only the last 4 digits are saved. "
                + "In-kind donations are not listed because they are not money."),
                BorderLayout.SOUTH);
    }

    /** Reloads the payments. */
    @Override
    public void refresh() {
        tableModel.setRowCount(0);
        for (Payment payment : controller.listPayments()) {
            tableModel.addRow(new Object[]{
                    payment.createdAt().format(DATE_FORMAT),
                    payment.donorName(),
                    payment.paidWith(),
                    payment.maskedAccount(),
                    String.format(Locale.US, "EGP %,.2f", payment.amount()),
                    payment.status(),
                    payment.reference(),
                    payment.receiptNumber(),
                    payment.reason()});
        }
    }
}
