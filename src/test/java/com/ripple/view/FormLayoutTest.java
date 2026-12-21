package com.ripple.view;

import com.ripple.TestDatabase;
import com.ripple.controller.EventController;
import com.ripple.controller.LookupController;
import com.ripple.controller.LookupKind;
import com.ripple.controller.VolunteerController;
import com.ripple.repository.Database;
import com.ripple.repository.DonationTypeRepository;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.EventService;
import com.ripple.service.LookupService;
import com.ripple.service.VolunteerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the forms fit in the smallest window (1000 x 650). No window is opened. */
class FormLayoutTest {

    /** Space left for a screen in the smallest window, next to the sidebar. */
    private static final int WIDTH = 780;
    private static final int HEIGHT = 590;

    @TempDir
    Path tempDir;

    private LookupController lookups;
    private EventController events;
    private VolunteerController volunteers;

    @BeforeEach
    void setUp() {
        Database db = TestDatabase.create(tempDir);
        EventRepository eventRepository = new EventRepository(db);
        VolunteerRepository volunteerRepository = new VolunteerRepository(db);
        lookups = new LookupController(new LookupService<>(new DonationTypeRepository(db), "Donation type"),
                new LookupService<>(new EventCategoryRepository(db), "Event category"));
        events = new EventController(new EventService(eventRepository), eventRepository, volunteerRepository);
        volunteers = new VolunteerController(volunteerRepository,
                new VolunteerService(volunteerRepository, new VolunteerHoursRepository(db), eventRepository));
        // the longest event name allowed, so the event boxes are as wide as they can get
        assertTrue(events.saveEvent(null, "W".repeat(100), lookups.listEventCategories().get(0).getId(),
                "2026-12-15", "", "").success());
        assertTrue(volunteers.saveVolunteer(null, "Sara Hassan", "", "", "", "").success());
    }

    @Test
    void theLookupNameFieldIsWideEnoughToReadAName() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LookupTablePanel panel = new LookupTablePanel(lookups, LookupKind.DONATION_TYPE, new StatusBar());
            layOut(panel);
            // the search box is the first text field, then name and description
            List<JTextField> fields = all(panel, JTextField.class).toList();
            assertTrue(fields.get(1).getWidth() >= 150, "name field is " + fields.get(1).getWidth() + " wide");
            assertTrue(fields.get(2).getWidth() >= 150, "description field is " + fields.get(2).getWidth() + " wide");
        });
    }

    @Test
    void everyVolunteerButtonAndFieldIsVisible() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VolunteersPanel panel = new VolunteersPanel(volunteers, events, new StatusBar());
            panel.refresh();
            JTabbedPane tabs = all(panel, JTabbedPane.class).findFirst().orElseThrow();
            for (int tab = 0; tab < tabs.getTabCount(); tab++) {
                tabs.setSelectedIndex(tab);
                layOut(panel);
                Container page = (Container) tabs.getSelectedComponent();
                Stream.concat(all(page, AbstractButton.class).filter(b -> !b.getText().isEmpty()),
                        all(page, JTextField.class)).forEach(c -> assertInside(page, c));
            }
        });
    }

    @Test
    void loggingHoursFromTheScreenAddsARow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VolunteersPanel panel = new VolunteersPanel(volunteers, events, new StatusBar());
            panel.refresh();
            all(panel, JTable.class).findFirst().orElseThrow().setRowSelectionInterval(0, 0);
            Container page = (Container) all(panel, JTabbedPane.class).findFirst().orElseThrow().getComponentAt(1);
            // the date is already filled in with today
            all(page, JTextField.class).findFirst().orElseThrow().setText("3.5");
            all(page, AbstractButton.class).filter(b -> "Log hours".equals(b.getText()))
                    .findFirst().orElseThrow().doClick();

            JTable hours = all(page, JTable.class).findFirst().orElseThrow();
            assertEquals(1, hours.getRowCount());
            assertEquals(3.5, hours.getValueAt(0, 1));
        });
    }

    private static void assertInside(Container page, JComponent component) {
        Rectangle area = SwingUtilities.convertRectangle(component.getParent(), component.getBounds(), page);
        String name = component instanceof AbstractButton button ? button.getText() : "text field";
        assertTrue(area.width >= 40 && area.height >= 15, name + " is too small: " + area);
        assertTrue(new Rectangle(page.getSize()).contains(area), name + " is cut off: " + area);
        assertTrue(new Rectangle(component.getParent().getSize()).contains(component.getBounds()),
                name + " is cut off: " + component.getBounds());
    }

    private static void layOut(Container panel) {
        panel.setSize(WIDTH, HEIGHT);
        layOutChildren(panel);
    }

    private static void layOutChildren(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container inner) {
                layOutChildren(inner);
            }
        }
    }

    private static <T> Stream<T> all(Container root, Class<T> type) {
        return Arrays.stream(root.getComponents()).flatMap(c -> Stream.concat(
                type.isInstance(c) ? Stream.of(type.cast(c)) : Stream.empty(),
                c instanceof Container inner ? all(inner, type) : Stream.empty()));
    }
}
