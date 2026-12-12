package com.vrs.dao;

import com.vrs.model.Customer;
import java.sql.*;

public class CustomerDAO {

    public boolean register(Customer c) throws SQLException {
        String sql = "INSERT INTO customers (name, phone, address, email, username, password_hash) VALUES (?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getPhone());
            ps.setString(3, c.getAddress());
            ps.setString(4, c.getEmail());
            ps.setString(5, c.getUsername());
            ps.setString(6, c.getPasswordHash());
            return ps.executeUpdate() > 0;
        }
    }

    public Customer login(String username, String passwordHash) throws SQLException {
        String sql = "SELECT * FROM customers WHERE username=? AND password_hash=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public Customer findById(int customerId) throws SQLException {
        String sql = "SELECT * FROM customers WHERE customer_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getInt("customer_id"), rs.getString("name"), rs.getString("phone"),
                rs.getString("address"), rs.getString("email"),
                rs.getString("username"), rs.getString("password_hash"));
    }
}
