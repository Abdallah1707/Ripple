package com.ripple.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.ripple.TestDatabase;
import com.ripple.controller.EventController;
import com.ripple.controller.LookupController;
import com.ripple.model.EventStatus;
import com.ripple.repository.Database;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.EventService;
import com.ripple.service.LookupService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the actual Swing controls without opening a window. */
class EventsPanelTest {
    @TempDir
    Path tempDir;

    @Test
    void stageButtonsAndAttendanceFollowTheSelectedEvent() throws Exception {
        Database db = TestDatabase.create(tempDir);
        EventRepository events = new EventRepository(db);
        EventController controller = new EventController(new EventService(events), events, new VolunteerRepository(db));
        LookupController lookups = new LookupController(null,
                new LookupService<>(new EventCategoryRepository(db), "Event category"));
        controller.saveEvent(null, "Workshop", lookups.listEventCategories().getFirst().getId(), "2026-12-15", "", "");

        SwingUtilities.invokeAndWait(() -> {
            EventsPanel panel = new EventsPanel(controller, lookups, new StatusBar());
            panel.refresh();
            JTable table = tableWith(panel, "Stage");
            JTable attendees = tableWith(panel, "Attended");
            table.setRowSelectionInterval(0, 0);
            JButton register = button(panel, "Register attendee");
            assertFalse(register.isEnabled());
            button(panel, "Open").doClick();
            assertTrue(register.isEnabled());
            components(panel).filter(JTextField.class::isInstance).map(JTextField.class::cast)
                    .filter(f -> "Full name".equals(f.getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT)))
                    .findFirst().orElseThrow().setText("Mona");
            register.doClick();
            assertEquals("TKT-0001-0001", attendees.getValueAt(0, attendees.getColumnModel().getColumnIndex("Ticket")));
            int column = attendees.getColumnModel().getColumnIndex("Attended");
            assertFalse(attendees.isCellEditable(0, column));
            button(panel, "Start").doClick();
            assertFalse(register.isEnabled());
            assertTrue(attendees.editCellAt(0, column));
            ((JCheckBox) attendees.getEditorComponent()).doClick();
            button(panel, "Complete").doClick();
            assertEquals(Boolean.TRUE, attendees.getValueAt(0, column));
            assertFalse(attendees.isCellEditable(0, column));
            for (String label : new String[]{"Update", "Delete", "Open", "Start", "Complete", "Cancel event"}) {
                assertFalse(button(panel, label).isEnabled(), label);
            }
        });

        Database reopened = new Database(tempDir.resolve("test.db").toString());
        reopened.initialize();
        EventRepository reloaded = new EventRepository(reopened);
        var saved = reloaded.findAll().getFirst();
        assertEquals(EventStatus.COMPLETED, saved.getStatus());
        var attendee = reloaded.findAttendees(saved.getId()).getFirst();
        assertEquals("TKT-0001-0001", attendee.getTicketNumber());
        assertTrue(attendee.isAttended());
    }

    private static Stream<Component> components(Component component) {
        if (component instanceof Container container) {
            return Stream.concat(Stream.of(component), Arrays.stream(container.getComponents())
                    .flatMap(EventsPanelTest::components));
        }
        return Stream.of(component);
    }

    private static JButton button(Container panel, String label) {
        return components(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(b -> label.equals(b.getText())).findFirst().orElseThrow();
    }

    private static JTable tableWith(Container panel, String column) {
        return components(panel).filter(JTable.class::isInstance).map(JTable.class::cast)
                .filter(t -> ((javax.swing.table.DefaultTableModel) t.getModel()).findColumn(column) >= 0)
                .findFirst().orElseThrow();
    }
}
