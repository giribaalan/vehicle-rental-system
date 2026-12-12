package com.vrs.controller;

import com.vrs.dao.VehicleDAO;
import com.vrs.model.Vehicle;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.sql.SQLException;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleDAO vehicleDAO = new VehicleDAO();

    @GetMapping
    public ResponseEntity<?> getAll() {
        try {
            List<Vehicle> list = vehicleDAO.getAllVehicles();
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam(required = false) String type,
                                    @RequestParam(required = false) Double maxPrice) {
        try {
            List<Vehicle> list = vehicleDAO.searchAvailable(type, maxPrice);
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/add")
    public ResponseEntity<?> add(@RequestBody Map<String, Object> request, HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            Vehicle v = new Vehicle();
            v.setVehicleName((String) request.get("vehicleName"));
            v.setType((String) request.get("type"));
            v.setRentPerDay(Double.parseDouble(request.get("rentPerDay").toString()));
            v.setStatus((String) request.get("status"));
            
            boolean ok = vehicleDAO.addVehicle(v);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Vehicle added successfully"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Failed to add vehicle"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/update")
    public ResponseEntity<?> update(@RequestBody Map<String, Object> request, HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            Vehicle v = new Vehicle();
            v.setVehicleId(Integer.parseInt(request.get("vehicleId").toString()));
            v.setVehicleName((String) request.get("vehicleName"));
            v.setType((String) request.get("type"));
            v.setRentPerDay(Double.parseDouble(request.get("rentPerDay").toString()));
            v.setStatus((String) request.get("status"));

            boolean ok = vehicleDAO.updateVehicle(v);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Vehicle updated successfully"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Failed to update vehicle"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/delete")
    public ResponseEntity<?> delete(@RequestBody Map<String, Object> request, HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            int id = Integer.parseInt(request.get("vehicleId").toString());
            boolean ok = vehicleDAO.deleteVehicle(id);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Vehicle deleted successfully"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Failed to delete vehicle"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/status")
    public ResponseEntity<?> setStatus(@RequestBody Map<String, Object> request, HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            int id = Integer.parseInt(request.get("vehicleId").toString());
            String status = (String) request.get("status");
            boolean ok = vehicleDAO.setStatus(id, status);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Status updated successfully"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Failed to update status"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }
}
