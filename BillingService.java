package com.vrs.service;

import com.vrs.dao.CouponDAO;
import com.vrs.model.Coupon;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Extra feature set: automatic charge calculation including
 * coupon discounts and late-return penalties.
 */
public class BillingService {

    private static final double LATE_FEE_PER_DAY = 300.0; // flat penalty per day late
    private final CouponDAO couponDAO = new CouponDAO();

    public long daysBetween(Date start, Date end) {
        long days = ChronoUnit.DAYS.between(start.toLocalDate(), end.toLocalDate());
        return Math.max(days, 1); // minimum 1 day rental
    }

    public double calculateBaseAmount(double rentPerDay, Date start, Date end) {
        return rentPerDay * daysBetween(start, end);
    }

    /** Returns the discount amount for a coupon code, or 0 if invalid/expired. Throws if code unknown when non-empty. */
    public double applyCoupon(String code, double baseAmount) throws SQLException {
        if (code == null || code.trim().isEmpty()) return 0.0;
        Coupon c = couponDAO.findValidCoupon(code.trim().toUpperCase());
        if (c == null) return -1; // sentinel: invalid coupon, caller should warn user
        return baseAmount * (c.getDiscountPercent() / 100.0);
    }

    /** Late fee if returned after the agreed end date. */
    public double calculateLateFee(Date agreedEnd, LocalDate actualReturn) {
        long lateDays = ChronoUnit.DAYS.between(agreedEnd.toLocalDate(), actualReturn);
        return lateDays > 0 ? lateDays * LATE_FEE_PER_DAY : 0.0;
    }
}
