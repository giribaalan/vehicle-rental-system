package com.vrs.controller;

import com.vrs.dao.CouponDAO;
import com.vrs.model.Coupon;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponDAO couponDAO = new CouponDAO();

    @GetMapping
    public ResponseEntity<?> getAll(HttpSession session) {
        if (!"Admin".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Admin access required"));
        }

        try {
            List<Coupon> list = couponDAO.getAllCoupons();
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
            if (request.get("code") == null || request.get("code").toString().isBlank()
                    || request.get("discountPercent") == null || request.get("validUntil") == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Code, discount percentage, and expiry date are required"));
            }
            Coupon c = new Coupon();
            c.setCode(request.get("code").toString().trim().toUpperCase());
            double discountPercent = Double.parseDouble(request.get("discountPercent").toString());
            if (discountPercent <= 0 || discountPercent > 100) {
                return ResponseEntity.badRequest().body(Map.of("message", "Discount percentage must be between 0 and 100"));
            }
            c.setDiscountPercent(discountPercent);
            c.setValidUntil(Date.valueOf((String) request.get("validUntil")));
            c.setActive(true);

            boolean ok = couponDAO.addCoupon(c);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Coupon created successfully"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Failed to create coupon. Code may already exist."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid coupon data: " + e.getMessage()));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validate(@RequestParam String code) {
        if (code == null || code.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Coupon code cannot be empty"));
        }

        try {
            Coupon c = couponDAO.findValidCoupon(code.trim().toUpperCase());
            if (c != null) {
                return ResponseEntity.ok(c);
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Invalid or expired coupon code"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }
}
