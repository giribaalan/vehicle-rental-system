package com.vrs.dao;

import java.sql.*;

public class AdminDAO {

    public boolean login(String username, String passwordHash) throws SQLException {
        String sql = "SELECT admin_id FROM admins WHERE username=? AND password_hash=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
