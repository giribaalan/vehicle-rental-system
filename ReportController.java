package com.vrs.controller;

import com.vrs.dao.VehicleDAO;
import com.vrs.model.Vehicle;
import com.vrs.service.ReportService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService = new ReportService();
    private final VehicleDAO vehicleDAO = new VehicleDAO();

    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboardSummary(HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            double totalRevenue = reportService.totalRevenue();
            long activeRentals = reportService.activeRentalCount();
            Map<String, Double> monthlyRevenue = reportService.monthlyRevenue();
            
            // Calculate inventory status counts
            List<Vehicle> vehicles = vehicleDAO.getAllVehicles();
            int available = 0;
            int rented = 0;
            int maintenance = 0;
            for (Vehicle v : vehicles) {
                if ("Available".equalsIgnoreCase(v.getStatus())) {
                    available++;
                } else if ("Rented".equalsIgnoreCase(v.getStatus())) {
                    rented++;
                } else if ("Maintenance".equalsIgnoreCase(v.getStatus())) {
                    maintenance++;
                }
            }
            
            Map<String, Integer> inventoryStatus = new HashMap<>();
            inventoryStatus.put("Available", available);
            inventoryStatus.put("Rented", rented);
            inventoryStatus.put("Maintenance", maintenance);
            inventoryStatus.put("Total", vehicles.size());

            Map<String, Object> summary = new HashMap<>();
            summary.put("totalRevenue", totalRevenue);
            summary.put("activeRentals", activeRentals);
            summary.put("monthlyRevenue", monthlyRevenue);
            summary.put("inventoryStatus", inventoryStatus);
            summary.put("completedRentals", reportService.completedRentals());

            return ResponseEntity.ok(summary);
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }
}
