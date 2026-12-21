package com.ripple.view;

import com.ripple.communication.MessageLogEntry;
import com.ripple.controller.Audience;
import com.ripple.controller.CommunicationController;
import com.ripple.controller.EventController;
import com.ripple.controller.Result;
import com.ripple.model.ContactChannel;
import com.ripple.model.Event;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The Communication screen: send a message to a group, remind an event's attendees,
 * and see the message log.
 */
public class CommunicationPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CommunicationController communicationController;
    private final EventController eventController;
    private final StatusBar statusBar;

    private final JComboBox<Audience> audienceBox = new JComboBox<>(Audience.values());
    private final JComboBox<Event> eventBox = new JComboBox<>();
    private final JComboBox<ContactChannel> channelBox = new JComboBox<>(ContactChannel.values());
    private final JTextField subjectField = new JTextField(30);
    private final JTextArea bodyArea = new JTextArea(4, 30);
    private final JLabel lengthLabel = new JLabel();
    private final JComboBox<Event> reminderEventBox = new JComboBox<>();
    private final JComboBox<ContactChannel> reminderChannelBox = new JComboBox<>(ContactChannel.values());
    private final DefaultTableModel tableModel;

    /** Builds the screen. */
    public CommunicationPanel(CommunicationController communicationController, EventController eventController,
                              StatusBar statusBar) {
        super(new BorderLayout(0, 8));
        this.communicationController = communicationController;
        this.eventController = eventController;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel forms = new JPanel(new BorderLayout(0, 8));
        forms.add(buildForm(), BorderLayout.CENTER);
        forms.add(buildReminderForm(), BorderLayout.SOUTH);
        add(forms, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"Sent at", "Channel", "Recipient", "Subject", "Message", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("Message log"));
        logPanel.add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);
        add(logPanel, BorderLayout.CENTER);

        audienceBox.addActionListener(e -> eventBox.setEnabled(audienceBox.getSelectedItem() == Audience.EVENT_ATTENDEES));
        eventBox.setEnabled(false);
        channelBox.addActionListener(e -> updateLengthLabel());
        bodyArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateLengthLabel();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateLengthLabel();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateLengthLabel();
            }
        });
        updateLengthLabel();
    }

    /** The send form. */
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Send a message to a group"));
        bodyArea.setLineWrap(true);
        bodyArea.setWrapStyleWord(true);

        addRow(form, 0, new JLabel("Send to"), audienceBox);
        addRow(form, 1, new JLabel("Event"), eventBox);
        addRow(form, 2, new JLabel("Channel"), channelBox);
        addRow(form, 3, new JLabel("Subject"), subjectField);
        addRow(form, 4, new JLabel("Message"), new JScrollPane(bodyArea));
        addRow(form, 5, new JLabel(), lengthLabel);

        FormHelper.placeholder(subjectField, "e.g. Thank you for your support");
        subjectField.setToolTipText("Used for email; SMS messages have no subject");
        channelBox.setToolTipText("SMS messages are limited to "
                + communicationController.getMessageLimit(ContactChannel.SMS) + " characters, social media "
                + "messages to " + communicationController.getMessageLimit(ContactChannel.SOCIAL)
                + "; only donors have a social handle; WhatsApp uses the phone number");
        FormHelper.onEnter(this::send, subjectField);
        addRow(form, 6, new JLabel(), FormHelper.button("Send",
                "Send this message to everyone in the chosen group", this::send));

        JLabel simulatedNote = new JLabel("Simulated — no real email, SMS, social media or WhatsApp message is sent.");
        simulatedNote.setForeground(new Color(180, 90, 0));
        simulatedNote.setFont(simulatedNote.getFont().deriveFont(Font.BOLD));
        addRow(form, 7, new JLabel(), simulatedNote);
        return form;
    }

    /** The event reminder form: pick an event and a channel, and every attendee is reminded. */
    private JPanel buildReminderForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Remind an event's attendees"));
        reminderEventBox.setToolTipText("Events that are over, Completed or Cancelled can't get a reminder");
        reminderChannelBox.setToolTipText("The reminder has the event's name, date and location");
        addRow(form, 0, new JLabel("Event"), reminderEventBox);
        addRow(form, 1, new JLabel("Channel"), reminderChannelBox);
        addRow(form, 2, new JLabel(), FormHelper.button("Send reminder",
                "Send the event's name, date and location to all its attendees", this::sendReminder));
        return form;
    }

    private void sendReminder() {
        Event event = (Event) reminderEventBox.getSelectedItem();
        ContactChannel channel = (ContactChannel) reminderChannelBox.getSelectedItem();
        statusBar.showResult(communicationController.sendReminder(event == null ? null : event.getId(),
                channel == null ? null : channel.name()));
        refresh(); // the reminders are in the log
    }

    /** Adds a label and field row. */
    private void addRow(JPanel form, int row, JLabel label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridy = row;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridx = 0;
        form.add(label, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
    }

    /** Shows the message length and the limit for SMS or Social. */
    private void updateLengthLabel() {
        int length = bodyArea.getText().length();
        ContactChannel channel = (ContactChannel) channelBox.getSelectedItem();
        int limit = communicationController.getMessageLimit(channel); // 0 means no limit
        String text = limit == 0 ? length + " characters"
                : length + " / " + limit + " characters (" + channel + " limit)";
        if (channel == ContactChannel.SOCIAL) {
            text += " · only donors with a social handle receive it";
        }
        lengthLabel.setText(text);
        lengthLabel.setForeground(limit > 0 && length > limit ? Color.RED : Color.DARK_GRAY);
    }

    private void send() {
        Audience audience = (Audience) audienceBox.getSelectedItem();
        Event event = (Event) eventBox.getSelectedItem();
        ContactChannel channel = (ContactChannel) channelBox.getSelectedItem();
        Result result = communicationController.sendToGroup(audience,
                event == null ? null : event.getId(),
                channel == null ? null : channel.name(),
                subjectField.getText(), bodyArea.getText());
        statusBar.showResult(result);
        refresh(); // skipped messages are logged too
    }

    /** Puts the events in a box and keeps the old selection. */
    private static void fillEvents(JComboBox<Event> box, List<Event> events) {
        Event selected = (Event) box.getSelectedItem();
        box.removeAllItems();
        for (Event event : events) {
            box.addItem(event);
            if (selected != null && event.getId() == selected.getId()) {
                box.setSelectedItem(event);
            }
        }
    }

    /** Reloads the events and message log. */
    @Override
    public void refresh() {
        List<Event> events = eventController.listEvents();
        fillEvents(eventBox, events);
        fillEvents(reminderEventBox, events);

        tableModel.setRowCount(0);
        for (MessageLogEntry entry : communicationController.listMessageLog()) {
            tableModel.addRow(new Object[]{
                    entry.sentAt().format(DATE_FORMAT),
                    entry.channel(),
                    entry.recipient(),
                    entry.subject(),
                    entry.body(),
                    entry.status()});
        }
    }
}
