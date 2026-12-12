package com.vrs.dao;

import com.vrs.model.Rental;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RentalDAO {

    public int createRental(Rental r) throws SQLException {
        String sql = "INSERT INTO rentals (customer_id, vehicle_id, start_date, end_date, base_amount, " +
                "discount_amount, late_fee, total_amount, coupon_code, status) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getCustomerId());
            ps.setInt(2, r.getVehicleId());
            ps.setDate(3, r.getStartDate());
            ps.setDate(4, r.getEndDate());
            ps.setDouble(5, r.getBaseAmount());
            ps.setDouble(6, r.getDiscountAmount());
            ps.setDouble(7, r.getLateFee());
            ps.setDouble(8, r.getTotalAmount());
            ps.setString(9, r.getCouponCode());
            ps.setString(10, r.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return -1;
    }

    public List<Rental> getRentalsByCustomer(int customerId) throws SQLException {
        String sql = "SELECT * FROM rentals WHERE customer_id=? ORDER BY rental_id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Rental> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public List<Rental> getAllRentals() throws SQLException {
        String sql = "SELECT * FROM rentals ORDER BY rental_id DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            List<Rental> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    /** Extra feature: complete a rental, recording actual return date + updated late fee/total. */
    public boolean completeRental(int rentalId, Date actualReturn, double lateFee, double newTotal) throws SQLException {
        String sql = "UPDATE rentals SET status='Completed', actual_return_date=?, late_fee=?, total_amount=? " +
                "WHERE rental_id=? AND status='Active'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, actualReturn);
            ps.setDouble(2, lateFee);
            ps.setDouble(3, newTotal);
            ps.setInt(4, rentalId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Extra feature: cancel a booking before it starts. */
    public boolean cancelRental(int rentalId) throws SQLException {
        String sql = "UPDATE rentals SET status='Cancelled' WHERE rental_id=? AND status='Active'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, rentalId);
            return ps.executeUpdate() > 0;
        }
    }

    public Rental findById(int rentalId) throws SQLException {
        String sql = "SELECT * FROM rentals WHERE rental_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, rentalId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    /** Extra feature: revenue report grouped by date, for admin Reports panel. */
    public double getTotalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_amount),0) AS rev FROM rentals WHERE status='Completed'";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble("rev");
        }
        return 0;
    }

    private Rental map(ResultSet rs) throws SQLException {
        Rental r = new Rental();
        r.setRentalId(rs.getInt("rental_id"));
        r.setCustomerId(rs.getInt("customer_id"));
        r.setVehicleId(rs.getInt("vehicle_id"));
        r.setStartDate(rs.getDate("start_date"));
        r.setEndDate(rs.getDate("end_date"));
        r.setActualReturnDate(rs.getDate("actual_return_date"));
        r.setBaseAmount(rs.getDouble("base_amount"));
        r.setDiscountAmount(rs.getDouble("discount_amount"));
        r.setLateFee(rs.getDouble("late_fee"));
        r.setTotalAmount(rs.getDouble("total_amount"));
        r.setCouponCode(rs.getString("coupon_code"));
        r.setStatus(rs.getString("status"));
        return r;
    }
}
