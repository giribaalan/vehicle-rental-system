package com.vrs.dao;

import com.vrs.model.Coupon;
import java.sql.*;

/** Extra feature: coupon/discount lookup. */
public class CouponDAO {

    public Coupon findValidCoupon(String code) throws SQLException {
        String sql = "SELECT * FROM coupons WHERE code=? AND active=TRUE AND valid_until >= CURRENT_DATE";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Coupon c = new Coupon(rs.getString("code"), rs.getDouble("discount_percent"),
                            rs.getDate("valid_until"), rs.getBoolean("active"));
                    c.setCouponId(rs.getInt("coupon_id"));
                    return c;
                }
            }
        }
        return null;
    }

    public java.util.List<Coupon> getAllCoupons() throws SQLException {
        java.util.List<Coupon> list = new java.util.ArrayList<>();
        String sql = "SELECT * FROM coupons ORDER BY coupon_id DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Coupon c = new Coupon(rs.getString("code"), rs.getDouble("discount_percent"),
                        rs.getDate("valid_until"), rs.getBoolean("active"));
                c.setCouponId(rs.getInt("coupon_id"));
                list.add(c);
            }
        }
        return list;
    }

    public boolean addCoupon(Coupon c) throws SQLException {
        String sql = "INSERT INTO coupons (code, discount_percent, valid_until, active) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getCode());
            ps.setDouble(2, c.getDiscountPercent());
            ps.setDate(3, c.getValidUntil());
            ps.setBoolean(4, c.isActive());
            return ps.executeUpdate() > 0;
        }
    }
}
