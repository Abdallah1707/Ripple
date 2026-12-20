package com.ripple.repository;

import com.ripple.model.Distribution;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Saves and loads distributions in SQLite. */
public class DistributionRepository {

    private final Database database;

    public DistributionRepository(Database database) {
        this.database = database;
    }

    public List<Distribution> findAll() {
        String sql = "SELECT * FROM distributions ORDER BY distributed_on DESC, id DESC";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Distribution> distributions = new ArrayList<>();
            while (rows.next()) {
                distributions.add(readDistribution(rows));
            }
            return distributions;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load distributions", e);
        }
    }

    /** Number of distributions made in a year. */
    public int countInYear(int year) {
        return queryYear("SELECT COUNT(*) FROM distributions WHERE distributed_on >= ? AND distributed_on < ?",
                year);
    }

    /** Total estimated value of the distributions made in a year. */
    public double totalValueInYear(int year) {
        String sql = "SELECT COALESCE(SUM(estimated_value), 0) FROM distributions "
                + "WHERE distributed_on >= ? AND distributed_on < ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, LocalDate.of(year, 1, 1).toString());
            statement.setString(2, LocalDate.of(year + 1, 1, 1).toString());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.getDouble(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not add up the distributions", e);
        }
    }

    /** How many different beneficiaries received something in a year. */
    public int beneficiariesHelpedInYear(int year) {
        return queryYear("SELECT COUNT(DISTINCT beneficiary_id) FROM distributions "
                + "WHERE distributed_on >= ? AND distributed_on < ?", year);
    }

    /** Uses a new id on the first save and the original id when restoring a row. */
    public Distribution insert(Distribution distribution) {
        String sql = """
                INSERT INTO distributions (id, beneficiary_id, item, quantity, estimated_value, distributed_on, outcome)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING *
                """;
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (distribution.id() == 0) {
                statement.setNull(1, Types.INTEGER);
            } else {
                statement.setInt(1, distribution.id());
            }
            statement.setInt(2, distribution.beneficiaryId());
            statement.setString(3, distribution.item());
            statement.setInt(4, distribution.quantity());
            statement.setDouble(5, distribution.estimatedValue());
            statement.setString(6, distribution.distributedOn().toString());
            statement.setString(7, distribution.outcome());
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return readDistribution(rows);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the distribution", e);
        }
    }

    /** Returns the deleted row so a command can put it back. */
    public Distribution delete(int id) {
        String sql = "DELETE FROM distributions WHERE id = ? RETURNING *";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? readDistribution(rows) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not remove the distribution", e);
        }
    }

    /** Runs a count query whose two parameters are the first day of the year and of the next year. */
    private int queryYear(String sql, int year) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, LocalDate.of(year, 1, 1).toString());
            statement.setString(2, LocalDate.of(year + 1, 1, 1).toString());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not count the distributions", e);
        }
    }

    private Distribution readDistribution(ResultSet row) throws SQLException {
        return new Distribution(row.getInt("id"), row.getInt("beneficiary_id"), row.getString("item"),
                row.getInt("quantity"), row.getDouble("estimated_value"),
                LocalDate.parse(row.getString("distributed_on")), row.getString("outcome"));
    }
}
