package com.ripple.view;

import com.ripple.controller.EventController;
import com.ripple.controller.Result;
import com.ripple.controller.VolunteerController;
import com.ripple.model.Event;
import com.ripple.model.Volunteer;
import com.ripple.model.VolunteerHours;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Dimension;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Volunteers screen: table, form, assigning to events, and the hours / certificate tab.
 */
public class VolunteersPanel extends JPanel implements Refreshable {

    private final VolunteerController volunteerController;
    private final EventController eventController;
    private final StatusBar statusBar;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField nameField = new JTextField(18);
    private final JTextField emailField = new JTextField(18);
    private final JTextField phoneField = new JTextField(14);
    private final JTextField skillsField = new JTextField(24);
    private final JTextField availabilityField = new JTextField(24);
    private final JComboBox<Event> eventBox = new JComboBox<>();
    // hours tab
    private final JComboBox<Object> hoursEventBox = new JComboBox<>();
    private final JTextField hoursField = new JTextField(6);
    private final JTextField hoursDateField = new JTextField(10);
    private final JTextField hoursNotesField = new JTextField(20);
    private final DefaultTableModel hoursModel = new DefaultTableModel(
            new String[]{"Date", "Hours", "Event", "Notes"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel hoursTotalLabel = new JLabel("Total hours: 0");
    /** Event names by id, for the hours table. */
    private final Map<Integer, String> eventNames = new HashMap<>();
    /** Volunteers in the same order as the table. */
    private List<Volunteer> volunteers = new ArrayList<>();

    /** Builds the screen. */
    public VolunteersPanel(VolunteerController volunteerController, EventController eventController,
                           StatusBar statusBar) {
        super(new BorderLayout(0, 8));
        this.volunteerController = volunteerController;
        this.eventController = eventController;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new DefaultTableModel(new String[]{"Name", "Email", "Phone", "Skills", "Availability"}, 0) {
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

        FormHelper.placeholder(nameField, "Full name");
        FormHelper.placeholder(emailField, "name@example.com");
        FormHelper.placeholder(phoneField, "01012345678");
        FormHelper.placeholder(skillsField, "e.g. First aid, driving");
        FormHelper.placeholder(availabilityField, "e.g. Weekends");
        phoneField.setToolTipText("Optional; 8-15 digits");
        FormHelper.onEnter(this::onSave, nameField, emailField, phoneField, skillsField, availabilityField);

        FormHelper.placeholder(hoursField, "e.g. 3.5");
        FormHelper.placeholder(hoursDateField, "YYYY-MM-DD");
        FormHelper.placeholder(hoursNotesField, "Optional notes");
        FormHelper.onEnter(this::onLogHours, hoursField, hoursDateField, hoursNotesField);

        // fixed width, so a long event name can't push the buttons out of the window
        eventBox.setPreferredSize(new Dimension(320, eventBox.getPreferredSize().height));
        hoursEventBox.setPreferredSize(new Dimension(200, hoursEventBox.getPreferredSize().height));
        hoursEventBox.setMinimumSize(new Dimension(100, hoursEventBox.getPreferredSize().height));

        JPanel details = new JPanel(new BorderLayout(0, 8));
        details.add(buildForm(), BorderLayout.CENTER);
        details.add(buildAssignPanel(), BorderLayout.SOUTH);
        JTabbedPane south = new JTabbedPane();
        south.addTab("Volunteer details", details);
        south.addTab("Hours & certificate", buildHoursPanel());
        add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        volunteers = volunteerController.listVolunteers();
        tableModel.setRowCount(0);
        for (Volunteer v : volunteers) {
            tableModel.addRow(new Object[]{v.getName(), v.getEmail(), v.getPhone(), v.getSkills(),
                    v.getAvailability()});
        }
        eventBox.removeAllItems();
        hoursEventBox.removeAllItems();
        hoursEventBox.addItem("(No event)");
        eventNames.clear();
        for (Event event : eventController.listEvents()) {
            eventBox.addItem(event);
            hoursEventBox.addItem(event);
            eventNames.put(event.getId(), event.getName());
        }
        clearForm();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Add or edit a volunteer (* required)"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        addRow(form, c, 0, "Name: *", nameField, "Email:", emailField);
        addRow(form, c, 1, "Phone:", phoneField, "Skills:", skillsField);
        addRow(form, c, 2, "Availability:", availabilityField, null, null);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(FormHelper.button("Add", "Save the form as a new volunteer", this::onAdd));
        buttons.add(FormHelper.button("Update", "Save the form over the selected volunteer", this::onUpdate));
        buttons.add(FormHelper.button("Delete", "Delete the selected volunteer", this::onDelete));
        buttons.add(FormHelper.button("Clear", "Empty the form and unselect the row", this::clearForm));
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 4;
        form.add(buttons, c);
        return form;
    }

    private JPanel buildAssignPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Assign the selected volunteer to an event"));
        panel.add(new JLabel("Event:"));
        panel.add(eventBox);
        panel.add(FormHelper.button("Assign to event", "Assign the selected volunteer to the chosen event",
                this::onAssign));
        return panel;
    }

    private JPanel buildHoursPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Log hours for the volunteer selected in the table (* required)"));
        JTable hoursTable = new JTable(hoursModel);
        hoursTable.setRowHeight(22);
        JScrollPane scroll = new JScrollPane(hoursTable);
        scroll.setPreferredSize(new Dimension(400, 80));

        JPanel entry = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        addRow(entry, c, 0, "Hours: *", hoursField, "Date: *", hoursDateField);
        addRow(entry, c, 1, "Event:", hoursEventBox, "Notes:", hoursNotesField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(FormHelper.button("Log hours", "Save these hours for the selected volunteer", this::onLogHours));
        buttons.add(FormHelper.button("View certificate", "Show the selected volunteer's certificate",
                this::onViewCertificate));
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 4;
        entry.add(buttons, c);

        JPanel top = new JPanel(new BorderLayout());
        top.add(entry, BorderLayout.CENTER);
        top.add(hoursTotalLabel, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private static void addRow(JPanel form, GridBagConstraints c, int row, String label1, JComponent field1,
                               String label2, JComponent field2) {
        c.gridy = row;
        c.gridwidth = 1;
        c.gridx = 0;
        form.add(new JLabel(label1), c);
        c.gridx = 1;
        addStretched(form, c, field1);
        if (label2 != null) {
            c.gridx = 2;
            form.add(new JLabel(label2), c);
            c.gridx = 3;
            addStretched(form, c, field2);
        }
    }

    /** Adds a field that stretches with the form. */
    private static void addStretched(JPanel form, GridBagConstraints c, JComponent field) {
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
    }

    /** Updates the selected row, or adds a new one if nothing is selected. */
    private void onSave() {
        if (selectedVolunteer() == null) {
            onAdd();
        } else {
            onUpdate();
        }
    }

    private void onAdd() {
        showAndRefresh(volunteerController.saveVolunteer(null, nameField.getText(), emailField.getText(),
                phoneField.getText(), skillsField.getText(), availabilityField.getText()));
    }

    private void onUpdate() {
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a row to update first."));
            return;
        }
        showAndRefresh(volunteerController.saveVolunteer(selected.getId(), nameField.getText(),
                emailField.getText(), phoneField.getText(), skillsField.getText(), availabilityField.getText()));
    }

    private void onDelete() {
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a row to delete first."));
            return;
        }
        if (FormHelper.confirmDelete(this,
                "Delete '" + selected.getName() + "'? Their event assignments are removed too.")) {
            showAndRefresh(volunteerController.deleteVolunteer(selected.getId()));
        }
    }

    private void onAssign() {
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a volunteer in the table first."));
            return;
        }
        Event event = (Event) eventBox.getSelectedItem();
        statusBar.showResult(volunteerController.assignToEvent(selected.getId(), event == null ? 0 : event.getId()));
    }

    private void onLogHours() {
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a volunteer in the table first."));
            return;
        }
        Object chosen = hoursEventBox.getSelectedItem();
        int eventId = chosen instanceof Event event ? event.getId() : 0;
        Result result = volunteerController.logHours(selected.getId(), eventId, hoursField.getText(),
                hoursDateField.getText(), hoursNotesField.getText());
        statusBar.showResult(result);
        if (result.success()) {
            hoursField.setText("");
            hoursNotesField.setText("");
            refreshHours();
        }
    }

    private void onViewCertificate() {
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            statusBar.showResult(Result.fail("Select a volunteer in the table first."));
            return;
        }
        Result result = volunteerController.getCertificate(selected.getId());
        if (result.success()) {
            JOptionPane.showMessageDialog(this, result.message(), "Certificate – " + selected.getName(),
                    JOptionPane.PLAIN_MESSAGE);
        } else {
            statusBar.showResult(result);
        }
    }

    /** Reloads the hours table for the selected volunteer. */
    private void refreshHours() {
        hoursModel.setRowCount(0);
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            hoursTotalLabel.setText("Total hours: 0");
            return;
        }
        for (VolunteerHours entry : volunteerController.listHours(selected.getId())) {
            String event = entry.eventId() == null ? "" : eventNames.getOrDefault(entry.eventId(), "");
            hoursModel.addRow(new Object[]{entry.workDate(), entry.hours(), event, entry.notes()});
        }
        hoursTotalLabel.setText("Total hours: " + volunteerController.totalHours(selected.getId()));
    }

    /** Shows the result and reloads the table if it worked. */
    private void showAndRefresh(Result result) {
        statusBar.showResult(result);
        if (result.success()) {
            refresh();
        }
    }

    private Volunteer selectedVolunteer() {
        int row = FormHelper.selectedModelRow(table); // works with sorting and filtering
        return row < 0 ? null : volunteers.get(row);
    }

    private void fillFormFromSelection() {
        refreshHours();
        Volunteer selected = selectedVolunteer();
        if (selected == null) {
            return;
        }
        hoursDateField.setText(LocalDate.now().toString());
        nameField.setText(selected.getName());
        emailField.setText(selected.getEmail());
        phoneField.setText(selected.getPhone());
        skillsField.setText(selected.getSkills());
        availabilityField.setText(selected.getAvailability());
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        skillsField.setText("");
        availabilityField.setText("");
    }
}