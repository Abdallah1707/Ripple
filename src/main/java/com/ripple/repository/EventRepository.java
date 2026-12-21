package com.ripple.repository;

import com.ripple.model.Attendee;
import com.ripple.model.Event;
import com.ripple.model.EventStatus;
import com.ripple.model.EventCategory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database access for events and attendees.
 * Deleting an event also deletes its attendees and assignments.
 */
public class EventRepository {

    /** Loads events with their category. */
    private static final String SELECT_EVENT =
            "SELECT e.id, e.name, e.event_date, e.location, e.description, e.status, "
                    + "c.id AS category_id, c.name AS category_name, c.description AS category_description "
                    + "FROM events e JOIN event_categories c ON c.id = e.category_id ";

    /** Counts attendees of the Completed events between two dates. */
    private static final String COUNT_COMPLETED_ATTENDEES =
            "SELECT COUNT(*) FROM attendees a JOIN events e ON e.id = a.event_id "
                    + "WHERE e.event_date >= ? AND e.event_date < ? AND e.status = 'COMPLETED'";

    private final Database database;

    /** Creates the repository. */
    public EventRepository(Database database) {
        this.database = database;
    }

    /** All events, soonest first. */
    public List<Event> findAll() {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(
                     SELECT_EVENT + "ORDER BY e.event_date, e.name COLLATE NOCASE");
             ResultSet rows = statement.executeQuery()) {
            List<Event> result = new ArrayList<>();
            while (rows.next()) {
                result.add(toEvent(rows));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Finds an event by id. */
    public Optional<Event> findById(int id) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(SELECT_EVENT + "WHERE e.id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toEvent(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Saves a new event and sets its id. */
    public Event insert(Event event) {
        String sql = "INSERT INTO events (name, category_id, event_date, location, description, status) "
                + "VALUES (?, ?, ?, ?, ?, 'PLANNED')";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, event.getName());
            statement.setInt(2, event.getCategory().getId());
            statement.setString(3, event.getEventDate().toString());
            statement.setString(4, event.getLocation());
            statement.setString(5, event.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                event.setId(keys.getInt(1));
            }
            return event;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Reject a stale transition if another window has already changed the stage. */
    public boolean changeStatus(int id, EventStatus from, EventStatus to) {
        String sql = "UPDATE events SET status = ? WHERE id = ? AND status = ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, to.name());
            statement.setInt(2, id);
            statement.setString(3, from.name());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Updates an event. */
    public void update(Event event) {
        String sql = "UPDATE events SET name = ?, category_id = ?, event_date = ?, location = ?, description = ? "
                + "WHERE id = ? AND status = ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, event.getName());
            statement.setInt(2, event.getCategory().getId());
            statement.setString(3, event.getEventDate().toString());
            statement.setString(4, event.getLocation());
            statement.setString(5, event.getDescription());
            statement.setInt(6, event.getId());
            statement.setString(7, event.getStatus().name());
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Event changed during edit");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Deletes an event with its attendees and assignments. */
    public void delete(int id) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement("DELETE FROM events WHERE id = ? AND status IN ('PLANNED', 'OPEN')")) {
            statement.setInt(1, id);
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Event changed during deletion");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Number of events. */
    public int count() {
        try (Connection c = database.getConnection();
             Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM events")) {
            return rows.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Number of events held in a year. */
    public int countInYear(int year) {
        return countInYear(year, "SELECT COUNT(*) FROM events e WHERE e.event_date >= ? AND e.event_date < ?");
    }

    /** Number of events of one calendar year that are Completed. */
    public int countCompletedInYear(int year) {
        return countInYear(year, "SELECT COUNT(*) FROM events e WHERE e.event_date >= ? AND e.event_date < ? "
                + "AND e.status = 'COMPLETED'");
    }

    /** People registered for the Completed events of one calendar year. */
    public int countRegisteredInYear(int year) {
        return countInYear(year, COUNT_COMPLETED_ATTENDEES);
    }

    /** People who attended the Completed events of one calendar year. */
    public int countAttendedInYear(int year) {
        return countInYear(year, COUNT_COMPLETED_ATTENDEES + " AND a.attended = 1");
    }

    /** Runs a count whose two parameters are the first day of the year and of the next year. */
    private int countInYear(int year, String sql) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, LocalDate.of(year, 1, 1).toString());
            statement.setString(2, LocalDate.of(year + 1, 1, 1).toString());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Adds an attendee to an event and sets its id. */
    public Attendee addAttendee(Attendee attendee) {
        String sql = "INSERT INTO attendees (event_id, name, email, phone) "
                + "SELECT id, ?, ?, ? FROM events WHERE id = ? AND status = 'OPEN'";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            c.setAutoCommit(false);
            statement.setString(1, attendee.getName());
            statement.setString(2, attendee.getEmail());
            statement.setString(3, attendee.getPhone());
            statement.setInt(4, attendee.getEventId());
            try {
                if (statement.executeUpdate() != 1) {
                    throw new IllegalStateException("Registration is closed");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    attendee.setId(keys.getInt(1));
                }
                try (PreparedStatement ticket = c.prepareStatement(
                        "UPDATE attendees SET ticket_number = ? WHERE id = ?")) {
                    ticket.setString(1, attendee.getTicketNumber());
                    ticket.setInt(2, attendee.getId());
                    ticket.executeUpdate();
                }
                c.commit();
                return attendee;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** The attendee must belong to the selected event. */
    public boolean markAttendance(int eventId, int attendeeId, boolean attended) {
        String sql = "UPDATE attendees SET attended = ? WHERE event_id = ? AND id = ? "
                + "AND event_id IN (SELECT id FROM events WHERE status = 'ONGOING')";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setBoolean(1, attended);
            statement.setInt(2, eventId);
            statement.setInt(3, attendeeId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Attendees of an event, sorted by name. */
    public List<Attendee> findAttendees(int eventId) {
        String sql = "SELECT id, event_id, name, email, phone, ticket_number, attended FROM attendees WHERE event_id = ? "
                + "ORDER BY name COLLATE NOCASE";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setInt(1, eventId);
            try (ResultSet rows = statement.executeQuery()) {
                List<Attendee> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new Attendee(rows.getInt("id"), rows.getInt("event_id"), rows.getString("name"),
                            rows.getString("email"), rows.getString("phone"),
                            rows.getString("ticket_number"), rows.getBoolean("attended")));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    private static Event toEvent(ResultSet row) throws SQLException {
        EventCategory category = new EventCategory(row.getInt("category_id"), row.getString("category_name"),
                row.getString("category_description"));
        return new Event(row.getInt("id"), row.getString("name"), category,
                LocalDate.parse(row.getString("event_date")), row.getString("location"),
                row.getString("description")).withStatus(EventStatus.valueOf(row.getString("status")));
    }
}
