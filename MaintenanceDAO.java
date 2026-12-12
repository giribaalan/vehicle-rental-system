package com.vrs.dao;

import java.sql.*;

/** Extra feature: vehicle maintenance logging. */
public class MaintenanceDAO {

    public boolean logIssue(int vehicleId, String description, Date logDate) throws SQLException {
        String sql = "INSERT INTO maintenance_log (vehicle_id, description, log_date, resolved) VALUES (?,?,?,FALSE)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql);
                 PreparedStatement updateVehicle = con.prepareStatement(
                         "UPDATE vehicles SET status='Maintenance' WHERE vehicle_id=?")) {
            ps.setInt(1, vehicleId);
            ps.setString(2, description);
            ps.setDate(3, logDate);
                if (ps.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
                updateVehicle.setInt(1, vehicleId);
                if (updateVehicle.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public boolean markResolved(int logId) throws SQLException {
        String findVehicle = "SELECT vehicle_id FROM maintenance_log WHERE log_id=? AND resolved=FALSE";
        String resolveIssue = "UPDATE maintenance_log SET resolved=TRUE WHERE log_id=? AND resolved=FALSE";
        String restoreVehicle = "UPDATE vehicles SET status='Available' WHERE vehicle_id=? "
                + "AND NOT EXISTS (SELECT 1 FROM maintenance_log WHERE vehicle_id=? AND resolved=FALSE)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement find = con.prepareStatement(findVehicle);
                 PreparedStatement resolve = con.prepareStatement(resolveIssue);
                 PreparedStatement restore = con.prepareStatement(restoreVehicle)) {
                find.setInt(1, logId);
                int vehicleId;
                try (ResultSet result = find.executeQuery()) {
                    if (!result.next()) {
                        con.rollback();
                        return false;
                    }
                    vehicleId = result.getInt("vehicle_id");
                }
                resolve.setInt(1, logId);
                if (resolve.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
                restore.setInt(1, vehicleId);
                restore.setInt(2, vehicleId);
                restore.executeUpdate();
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
