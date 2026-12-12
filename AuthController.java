package com.vrs.controller;

import com.vrs.dao.AdminDAO;
import com.vrs.dao.CustomerDAO;
import com.vrs.model.Customer;
import com.vrs.util.PasswordUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AdminDAO adminDAO = new AdminDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request, HttpSession session) {
        String username = request.get("username");
        String password = request.get("password");
        String role = request.get("role"); // "Customer" or "Admin"

        if (username == null || username.isBlank() || password == null || password.isBlank()
                || role == null || role.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Missing parameters"));
        }

        username = username.trim();
        if (!"Admin".equalsIgnoreCase(role) && !"Customer".equalsIgnoreCase(role)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Role must be Admin or Customer"));
        }

        String hash = PasswordUtil.hash(password);

        try {
            if ("Admin".equalsIgnoreCase(role)) {
                boolean ok = adminDAO.login(username, hash);
                if (ok) {
                    session.setAttribute("role", "Admin");
                    session.setAttribute("username", username);
                    return ResponseEntity.ok(Map.of("role", "Admin", "username", username));
                }
            } else { // The role was validated as Customer above.
                Customer customer = customerDAO.login(username, hash);
                if (customer != null) {
                    session.setAttribute("role", "Customer");
                    session.setAttribute("username", username);
                    session.setAttribute("customerId", customer.getCustomerId());
                    session.setAttribute("customer", customer);
                    return ResponseEntity.ok(Map.of("role", "Customer", "username", username, "customer", customer));
                }
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid credentials"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {
        String name = request.get("name");
        String phone = request.get("phone");
        String address = request.get("address");
        String email = request.get("email");
        String username = request.get("username");
        String password = request.get("password");

        if (name == null || name.isBlank() || phone == null || phone.isBlank()
                || username == null || username.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Missing required fields"));
        }

        Customer c = new Customer();
        c.setName(name.trim());
        c.setPhone(phone.trim());
        c.setAddress(address);
        c.setEmail(email);
        c.setUsername(username.trim());
        c.setPasswordHash(PasswordUtil.hash(password));

        try {
            boolean ok = customerDAO.register(c);
            if (ok) {
                return ResponseEntity.ok(Map.of("message", "Registration successful!"));
            }
            return ResponseEntity.badRequest().body(Map.of("message", "Username or email already exists"));
        } catch (SQLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/current")
    public ResponseEntity<?> current(HttpSession session) {
        String role = (String) session.getAttribute("role");
        String username = (String) session.getAttribute("username");

        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Not logged in"));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("role", role);
        response.put("username", username);

        if ("Customer".equalsIgnoreCase(role)) {
            response.put("customerId", session.getAttribute("customerId"));
            response.put("customer", session.getAttribute("customer"));
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
