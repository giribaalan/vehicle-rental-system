package com.vrs.dao;

import com.vrs.model.Payment;
import java.sql.*;

public class PaymentDAO {

    public int recordPayment(Payment p) throws SQLException {
        String sql = "INSERT INTO payments (rental_id, amount, payment_mode, status) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getRentalId());
            ps.setDouble(2, p.getAmount());
            ps.setString(3, p.getPaymentMode());
            ps.setString(4, p.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return -1;
    }

    /** Extra feature: refund tracking for a cancelled rental. */
    public boolean refund(int rentalId) throws SQLException {
        String sql = "UPDATE payments SET status='Refunded' WHERE rental_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, rentalId);
            return ps.executeUpdate() > 0;
        }
    }
}
