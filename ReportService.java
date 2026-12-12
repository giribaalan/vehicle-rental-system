package com.vrs.service;

import com.vrs.dao.RentalDAO;
import com.vrs.model.Rental;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Extra feature: admin reporting — revenue totals and simple monthly breakdown. */
public class ReportService {

    private final RentalDAO rentalDAO = new RentalDAO();

    public double totalRevenue() throws SQLException {
        return rentalDAO.getTotalRevenue();
    }

    public Map<String, Double> monthlyRevenue() throws SQLException {
        List<Rental> all = rentalDAO.getAllRentals();
        Map<String, Double> byMonth = new TreeMap<>();
        for (Rental r : all) {
            if (!"Completed".equals(r.getStatus())) continue;
            String key = r.getActualReturnDate() != null
                    ? r.getActualReturnDate().toLocalDate().getYear() + "-" +
                      String.format("%02d", r.getActualReturnDate().toLocalDate().getMonthValue())
                    : "Unknown";
            byMonth.merge(key, r.getTotalAmount(), Double::sum);
        }
        return byMonth;
    }

    public long activeRentalCount() throws SQLException {
        return rentalDAO.getAllRentals().stream().filter(r -> "Active".equals(r.getStatus())).count();
    }

    public List<Rental> completedRentals() throws SQLException {
        return rentalDAO.getAllRentals().stream()
                .filter(r -> "Completed".equals(r.getStatus()))
                .collect(Collectors.toList());
    }
}
