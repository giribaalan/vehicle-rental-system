package com.vrs.dao;

import com.vrs.model.Vehicle;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VehicleDAO {

    public List<Vehicle> getAllVehicles() throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT * FROM vehicles ORDER BY vehicle_id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    /** Extra feature: search/filter available vehicles by type and max price. */
    public List<Vehicle> searchAvailable(String type, Double maxPrice) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicles WHERE status='Available'");
        if (type != null && !type.isEmpty() && !type.equalsIgnoreCase("All")) sql.append(" AND type=?");
        if (maxPrice != null) sql.append(" AND rent_per_day<=?");

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int idx = 1;
            if (type != null && !type.isEmpty() && !type.equalsIgnoreCase("All")) ps.setString(idx++, type);
            if (maxPrice != null) ps.setDouble(idx++, maxPrice);
            List<Vehicle> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        }
    }

    public boolean addVehicle(Vehicle v) throws SQLException {
        String sql = "INSERT INTO vehicles (vehicle_name, type, rent_per_day, status) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, v.getVehicleName());
            ps.setString(2, v.getType());
            ps.setDouble(3, v.getRentPerDay());
            ps.setString(4, v.getStatus());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateVehicle(Vehicle v) throws SQLException {
        String sql = "UPDATE vehicles SET vehicle_name=?, type=?, rent_per_day=?, status=? WHERE vehicle_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, v.getVehicleName());
            ps.setString(2, v.getType());
            ps.setDouble(3, v.getRentPerDay());
            ps.setString(4, v.getStatus());
            ps.setInt(5, v.getVehicleId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteVehicle(int vehicleId) throws SQLException {
        String sql = "DELETE FROM vehicles WHERE vehicle_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, vehicleId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setStatus(int vehicleId, String status) throws SQLException {
        String sql = "UPDATE vehicles SET status=? WHERE vehicle_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, vehicleId);
            return ps.executeUpdate() > 0;
        }
    }

    public Vehicle findById(int vehicleId) throws SQLException {
        String sql = "SELECT * FROM vehicles WHERE vehicle_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, vehicleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    private Vehicle map(ResultSet rs) throws SQLException {
        return new Vehicle(rs.getInt("vehicle_id"), rs.getString("vehicle_name"),
                rs.getString("type"), rs.getDouble("rent_per_day"), rs.getString("status"));
    }
}
