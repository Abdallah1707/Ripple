package com.ripple.view;

import com.ripple.controller.ReportController;
import com.ripple.controller.ReportOutcome;
import com.ripple.facade.ImpactReport;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Locale;

/**
 * The Reports screen: choose a year, build the impact report and see the latest activity.
 * It only talks to {@link ReportController}.
 */
public class ReportsPanel extends JPanel implements Refreshable {

    private final ReportController controller;
    private final StatusBar statusBar;

    private final JSpinner yearSpinner = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(),
            ReportController.FIRST_YEAR, ReportController.LAST_YEAR, 1));
    private final JLabel donationsValue = newValueLabel();
    private final JLabel donationTotalValue = newValueLabel();
    private final JLabel eventsValue = newValueLabel();
    private final JLabel completedValue = newValueLabel();
    private final JLabel attendanceValue = newValueLabel();
    private final JLabel distributionsValue = newValueLabel();
    private final JLabel distributionTotalValue = newValueLabel();
    private final JLabel beneficiariesValue = newValueLabel();
    private final JLabel hoursValue = newValueLabel();
    private final DefaultTableModel typeModel = new DefaultTableModel(new String[]{"Donation type", "Value"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultListModel<String> activityModel = new DefaultListModel<>();

    /** Builds the screen. */
    public ReportsPanel(ReportController controller, StatusBar statusBar) {
        super(new BorderLayout(0, 14));
        this.controller = controller;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("Reports");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.add(new JLabel("Year:"));
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(yearSpinner, "#"); // 2026, not 2,026
        yearSpinner.setEditor(editor);
        controls.add(yearSpinner);
        controls.add(FormHelper.button("Build report", "Build the impact report for this year", this::build));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(title, BorderLayout.NORTH);
        top.add(controls, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.add(buildCards(), BorderLayout.NORTH);
        body.add(buildLower(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        showZeros();
    }

    @Override
    public void refresh() {
        activityModel.clear();
        var recent = controller.recentActivity();
        if (recent.isEmpty()) {
            activityModel.addElement("No activity yet.");
        } else {
            activityModel.addAll(recent);
        }
    }

    /** Asks for the report of the chosen year and shows it. */
    private void build() {
        ReportOutcome outcome = controller.buildReport(String.valueOf(yearSpinner.getValue()));
        statusBar.showResult(outcome.result());
        if (outcome.report() != null) {
            show(outcome.report());
        }
        refresh(); // the report adds a line to the log
    }

    private void show(ImpactReport report) {
        donationsValue.setText(formatCount(report.donationCount()));
        donationTotalValue.setText(formatMoney(report.donationTotal()));
        eventsValue.setText(formatCount(report.eventCount()));
        completedValue.setText(formatCount(report.completedEventCount()));
        attendanceValue.setText(formatPercent(report.attendanceRate()));
        distributionsValue.setText(formatCount(report.distributionCount()));
        distributionTotalValue.setText(formatMoney(report.distributionValue()));
        beneficiariesValue.setText(formatCount(report.beneficiariesHelped()));
        hoursValue.setText(String.format(Locale.US, "%,.1f", report.volunteerHours()));
        typeModel.setRowCount(0);
        report.donationValueByType().forEach((type, value) -> typeModel.addRow(new Object[]{type, formatMoney(value)}));
    }

    private void showZeros() {
        donationsValue.setText("0");
        donationTotalValue.setText(formatMoney(0));
        eventsValue.setText("0");
        completedValue.setText("0");
        attendanceValue.setText(formatPercent(0));
        distributionsValue.setText("0");
        distributionTotalValue.setText(formatMoney(0));
        beneficiariesValue.setText("0");
        hoursValue.setText("0.0");
    }

    /** Three rows of three cards. */
    private JPanel buildCards() {
        JPanel cards = new JPanel(new GridLayout(3, 3, 12, 12));
        cards.add(card("Donations", donationsValue));
        cards.add(card("Donation value", donationTotalValue));
        cards.add(card("Volunteer hours", hoursValue));
        cards.add(card("Events", eventsValue));
        cards.add(card("Completed events", completedValue));
        cards.add(card("Attendance rate (completed events)", attendanceValue));
        cards.add(card("Distributions", distributionsValue));
        cards.add(card("Distribution value", distributionTotalValue));
        cards.add(card("Beneficiaries helped", beneficiariesValue));
        return cards;
    }

    /** Donation value per type on the left, recent activity on the right. */
    private JPanel buildLower() {
        JTable typeTable = new JTable(typeModel);
        typeTable.setRowHeight(24);
        typeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane typeScroll = new JScrollPane(typeTable);
        typeScroll.setBorder(BorderFactory.createTitledBorder("Donation value by type"));

        JList<String> list = new JList<>(activityModel);
        list.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane activityScroll = new JScrollPane(list);
        activityScroll.setBorder(BorderFactory.createTitledBorder("Recent activity (newest first)"));

        JPanel lower = new JPanel(new GridLayout(1, 2, 12, 0));
        lower.add(typeScroll);
        lower.add(activityScroll);
        return lower;
    }

    /** One card with a number and a caption. */
    private static JPanel card(String caption, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 215)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel captionLabel = new JLabel(caption);
        captionLabel.setForeground(Color.GRAY);
        card.add(value, BorderLayout.CENTER);
        card.add(captionLabel, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel newValueLabel() {
        JLabel label = new JLabel("0");
        label.setFont(label.getFont().deriveFont(Font.BOLD, 22f));
        label.setForeground(new Color(30, 60, 90));
        return label;
    }

    private static String formatCount(int count) {
        return String.format(Locale.US, "%,d", count);
    }

    private static String formatPercent(double percent) {
        return String.format(Locale.US, "%.1f%%", percent);
    }

    private static String formatMoney(double amount) {
        return String.format(Locale.US, "EGP %,.2f", amount);
    }
}
