package com.ripple.repository;

import com.ripple.payment.Payment;
import com.ripple.payment.PaymentDetails;
import com.ripple.payment.PaymentMethod;
import com.ripple.payment.PaymentResult;
import com.ripple.payment.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for payments. Only the masked account is saved, never the full
 * number, the expiry date or the code.
 */
public class PaymentRepository {

    private final Database database;

    /** Creates the repository. */
    public PaymentRepository(Database database) {
        this.database = database;
    }

    /** Saves a payment attempt as Paid or Declined and returns its id. */
    public int insert(String donorName, PaymentDetails details, double amount, PaymentResult result) {
        String sql = "INSERT INTO payments (donor_name, method, account, amount, status, reference, reason, "
                + "receipt_number, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, '', ?)";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, donorName);
            statement.setString(2, details.method().name());
            statement.setString(3, details.maskedAccount());
            statement.setDouble(4, amount);
            statement.setString(5, (result.approved() ? PaymentStatus.PAID : PaymentStatus.DECLINED).name());
            statement.setString(6, result.reference());
            statement.setString(7, result.reason());
            statement.setString(8, LocalDateTime.now().toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Saves the receipt number of the donation this payment was for. */
    public void linkReceipt(int id, String receiptNumber) {
        update("UPDATE payments SET receipt_number = ? WHERE id = ?", receiptNumber, id);
    }

    /** Marks a payment as refunded. */
    public void markRefunded(int id, String reason) {
        update("UPDATE payments SET status = 'REFUNDED', reason = ? WHERE id = ?", reason, id);
    }

    /** All card and wallet payments, newest first. */
    public List<Payment> findAll() {
        String sql = "SELECT * FROM payments ORDER BY id DESC";
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Payment> result = new ArrayList<>();
            while (rows.next()) {
                result.add(new Payment(rows.getString("donor_name"),
                        PaymentMethod.valueOf(rows.getString("method")).getLabel(), rows.getString("account"),
                        rows.getDouble("amount"), PaymentStatus.valueOf(rows.getString("status")),
                        rows.getString("reference"), rows.getString("reason"), rows.getString("receipt_number"),
                        LocalDateTime.parse(rows.getString("created_at"))));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    private void update(String sql, String value, int id) {
        try (Connection c = database.getConnection();
             PreparedStatement statement = c.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.setInt(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }
}
