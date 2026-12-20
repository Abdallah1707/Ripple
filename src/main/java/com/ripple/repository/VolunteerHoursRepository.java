package com.ripple.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.ripple.model.VolunteerHours;

/**
 * Database access for the hours volunteers worked (table {@code volunteer_hours}).
 */
public class VolunteerHoursRepository {

    private final Database database;

    /** Creates the repository. */
    public VolunteerHoursRepository(Database database) {
        this.database = database;
    }

    /** Saves a new entry and sets its id. */
    public VolunteerHours insert(VolunteerHours entry) {
        String sql = "INSERT INTO volunteer_hours (volunteer_id, event_id, work_date, hours, notes) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, entry.volunteerId());
            if (entry.eventId() == null) {
                statement.setNull(2, Types.INTEGER);
            } else {
                statement.setInt(2, entry.eventId());
            }
            statement.setString(3, entry.workDate().toString());
            statement.setDouble(4, entry.hours());
            statement.setString(5, entry.notes());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return new VolunteerHours(keys.getInt(1), entry.volunteerId(), entry.eventId(), entry.workDate(),
                        entry.hours(), entry.notes());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** The hours of one volunteer, newest first. */
    public List<VolunteerHours> findByVolunteer(int volunteerId) {
        String sql = "SELECT id, volunteer_id, event_id, work_date, hours, notes FROM volunteer_hours "
                + "WHERE volunteer_id = ? ORDER BY work_date DESC, id DESC";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setInt(1, volunteerId);
            try (ResultSet rows = statement.executeQuery()) {
                List<VolunteerHours> result = new ArrayList<>();
                while (rows.next()) {
                    int eventId = rows.getInt("event_id");
                    Integer event = rows.wasNull() ? null : eventId;
                    result.add(new VolunteerHours(rows.getInt("id"), rows.getInt("volunteer_id"), event,
                            LocalDate.parse(rows.getString("work_date")), rows.getDouble("hours"),
                            rows.getString("notes") == null ? "" : rows.getString("notes")));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Total hours of one volunteer. 0 if there are none. */
    public double totalHours(int volunteerId) {
        String sql = "SELECT COALESCE(SUM(hours), 0) FROM volunteer_hours WHERE volunteer_id = ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setInt(1, volunteerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.getDouble(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Total hours all volunteers worked in a year. 0 if there are none. */
    public double totalHoursInYear(int year) {
        String sql = "SELECT COALESCE(SUM(hours), 0) FROM volunteer_hours WHERE work_date >= ? AND work_date < ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, LocalDate.of(year, 1, 1).toString());
            statement.setString(2, LocalDate.of(year + 1, 1, 1).toString());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.getDouble(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Names of the events this volunteer logged hours at, each once, sorted by name. */
    public List<String> findEventNames(int volunteerId) {
        String sql = "SELECT DISTINCT e.name FROM volunteer_hours h JOIN events e ON e.id = h.event_id "
                + "WHERE h.volunteer_id = ? ORDER BY e.name COLLATE NOCASE";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setInt(1, volunteerId);
            try (ResultSet rows = statement.executeQuery()) {
                List<String> names = new ArrayList<>();
                while (rows.next()) {
                    names.add(rows.getString(1));
                }
                return names;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }
}