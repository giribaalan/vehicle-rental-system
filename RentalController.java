package com.vrs.controller;

import com.vrs.dao.RentalDAO;
import com.vrs.model.Rental;
import com.vrs.service.RentalService;
import com.vrs.service.RentalService.BookingResult;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/rentals")
public class RentalController {

    private final RentalService rentalService = new RentalService();
    private final RentalDAO rentalDAO = new RentalDAO();

    @PostMapping("/book")
    public ResponseEntity<?> book(@RequestBody Map<String, String> request, HttpSession session) {
        String role = (String) session.getAttribute("role");
        Integer customerId = (Integer) session.getAttribute("customerId");

        if (!"Customer".equals(role) || customerId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Customer access required"));
        }

        try {
            if (request.get("vehicleId") == null || request.get("startDate") == null || request.get("endDate") == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Vehicle ID, start date, and end date are required"));
            }
            int vehicleId = Integer.parseInt(request.get("vehicleId"));
            Date start = Date.valueOf(request.get("startDate"));
            Date end = Date.valueOf(request.get("endDate"));
            if (vehicleId <= 0 || !end.after(start)) {
                return ResponseEntity.badRequest().body(Map.of("message", "Vehicle ID must be positive and end date must be after start date"));
            }
            String couponCode = request.get("couponCode");
            String paymentMode = request.get("paymentMode");
            if (paymentMode == null || !Set.of("Cash", "Card", "UPI").contains(paymentMode)) {
                return ResponseEntity.badRequest().body(Map.of("message", "Payment mode must be Cash, Card, or UPI"));
            }

            BookingResult result = rentalService.bookVehicle(customerId, vehicleId, start, end, couponCode, paymentMode);
            if (result.success) {
                return ResponseEntity.ok(Map.of("message", result.message, "rental", result.rental));
            } else {
                return ResponseEntity.badRequest().body(Map.of("message", result.message));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid booking data: " + e.getMessage()));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/return")
    public ResponseEntity<?> returnVehicle(@RequestBody Map<String, Object> request, HttpSession session) {
        String role = (String) session.getAttribute("role");
        Integer customerId = (Integer) session.getAttribute("customerId");
        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User session required"));
        }

        try {
            int rentalId = rentalId(request);
            if (!canManageRental(role, customerId, rentalId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "You cannot return this rental"));
            }
            BookingResult result = rentalService.returnVehicle(rentalId);
            if (result.success) {
                return ResponseEntity.ok(Map.of("message", result.message, "rental", result.rental));
            } else {
                return ResponseEntity.badRequest().body(Map.of("message", result.message));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/cancel")
    public ResponseEntity<?> cancel(@RequestBody Map<String, Object> request, HttpSession session) {
        String role = (String) session.getAttribute("role");
        Integer customerId = (Integer) session.getAttribute("customerId");
        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User session required"));
        }

        try {
            int rentalId = rentalId(request);
            if (!canManageRental(role, customerId, rentalId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "You cannot cancel this rental"));
            }
            BookingResult result = rentalService.cancelBooking(rentalId);
            if (result.success) {
                return ResponseEntity.ok(Map.of("message", result.message, "rental", result.rental));
            } else {
                return ResponseEntity.badRequest().body(Map.of("message", result.message));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/customer")
    public ResponseEntity<?> getCustomerRentals(HttpSession session) {
        String role = (String) session.getAttribute("role");
        Integer customerId = (Integer) session.getAttribute("customerId");

        if (!"Customer".equals(role) || customerId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Customer access required"));
        }

        try {
            List<Rental> list = rentalDAO.getRentalsByCustomer(customerId);
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllRentals(HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            List<Rental> list = rentalDAO.getAllRentals();
            return ResponseEntity.ok(list);
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    private int rentalId(Map<String, Object> request) {
        Object value = request.get("rentalId");
        if (value == null) {
            throw new IllegalArgumentException("rentalId is required");
        }
        try {
            int id = Integer.parseInt(value.toString());
            if (id <= 0) {
                throw new IllegalArgumentException("rentalId must be positive");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("rentalId must be a number");
        }
    }

    private boolean canManageRental(String role, Integer customerId, int rentalId) throws SQLException {
        if ("Admin".equals(role)) {
            return true;
        }
        if (!"Customer".equals(role) || customerId == null) {
            return false;
        }
        Rental rental = rentalDAO.findById(rentalId);
        return rental != null && rental.getCustomerId() == customerId;
    }
}
