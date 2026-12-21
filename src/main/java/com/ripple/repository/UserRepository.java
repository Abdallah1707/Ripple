package com.ripple.repository;

import com.ripple.model.User;
import com.ripple.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database access for users.
 * Password hashes have their own methods, because {@link User} doesn't carry them.
 */
public class UserRepository {

    private final Database database;

    /** Creates the repository. */
    public UserRepository(Database database) {
        this.database = database;
    }

    /** All users sorted by username. */
    public List<User> findAll() {
        String sql = "SELECT id, username, role, active FROM users ORDER BY username COLLATE NOCASE";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<User> result = new ArrayList<>();
            while (rows.next()) {
                result.add(toUser(rows));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Finds a user by id. */
    public Optional<User> findById(int id) {
        String sql = "SELECT id, username, role, active FROM users WHERE id = ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toUser(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Finds a user by username. Case is ignored because the column is NOCASE. */
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, role, active FROM users WHERE username = ?";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toUser(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Saves a new user with their password hash. Returns the user with its new id. */
    public User insert(User user, String passwordHash) {
        String sql = "INSERT INTO users (username, password_hash, role, active) VALUES (?, ?, ?, ?)";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.username());
            statement.setString(2, passwordHash);
            statement.setString(3, user.role().name());
            statement.setBoolean(4, user.active());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return new User(keys.getInt(1), user.username(), user.role(), user.active());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Updates the role and the active flag. The username never changes. */
    public void update(User user) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement("UPDATE users SET role = ?, active = ? WHERE id = ?")) {
            statement.setString(1, user.role().name());
            statement.setBoolean(2, user.active());
            statement.setInt(3, user.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** The saved password hash of a user. */
    public Optional<String> findPasswordHash(int userId) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement("SELECT password_hash FROM users WHERE id = ?")) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(rows.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Replaces the password hash of a user. */
    public void updatePasswordHash(int userId, String passwordHash) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            statement.setString(1, passwordHash);
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Number of users, active or not. */
    public int count() {
        return countWith("SELECT COUNT(*) FROM users");
    }

    /** Number of Admins who can still log in. */
    public int countActiveAdmins() {
        return countWith("SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active = 1");
    }

    private int countWith(String sql) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            return rows.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    private static User toUser(ResultSet row) throws SQLException {
        return new User(row.getInt("id"), row.getString("username"), UserRole.valueOf(row.getString("role")),
                row.getBoolean("active"));
    }
}
