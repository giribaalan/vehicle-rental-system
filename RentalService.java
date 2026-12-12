package com.vrs.service;

import com.vrs.dao.*;
import com.vrs.model.*;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;

/** Orchestrates booking, returning and cancelling rentals across DAOs. */
public class RentalService {

    private final RentalDAO rentalDAO = new RentalDAO();
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final BillingService billingService = new BillingService();

    public static class BookingResult {
        public final boolean success;
        public final String message;
        public final Rental rental;
        public BookingResult(boolean success, String message, Rental rental) {
            this.success = success; this.message = message; this.rental = rental;
        }
    }

    public BookingResult bookVehicle(int customerId, int vehicleId, Date start, Date end,
                                      String couponCode, String paymentMode) throws SQLException {
        Vehicle vehicle = vehicleDAO.findById(vehicleId);
        if (vehicle == null || !"Available".equals(vehicle.getStatus())) {
            return new BookingResult(false, "Vehicle is not available.", null);
        }
        if (!end.toLocalDate().isAfter(start.toLocalDate())) {
            return new BookingResult(false, "End date must be after start date.", null);
        }

        double base = billingService.calculateBaseAmount(vehicle.getRentPerDay(), start, end);
        double discount = billingService.applyCoupon(couponCode, base);
        if (discount < 0) {
            return new BookingResult(false, "Invalid or expired coupon code.", null);
        }
        double total = base - discount;

        Rental r = new Rental();
        r.setCustomerId(customerId);
        r.setVehicleId(vehicleId);
        r.setStartDate(start);
        r.setEndDate(end);
        r.setBaseAmount(base);
        r.setDiscountAmount(discount);
        r.setLateFee(0);
        r.setTotalAmount(total);
        r.setCouponCode((couponCode == null || couponCode.isEmpty()) ? null : couponCode.toUpperCase());
        r.setStatus("Active");

        int rentalId = rentalDAO.createRental(r);
        r.setRentalId(rentalId);

        vehicleDAO.setStatus(vehicleId, "Rented");
        paymentDAO.recordPayment(new Payment(rentalId, total, paymentMode, "Paid"));

        return new BookingResult(true, "Booking confirmed! Rental ID: " + rentalId, r);
    }

    /** Extra feature: return a vehicle, auto-computing any late fee, and freeing it for future bookings. */
    public BookingResult returnVehicle(int rentalId) throws SQLException {
        Rental r = rentalDAO.findById(rentalId);
        if (r == null || !"Active".equals(r.getStatus())) {
            return new BookingResult(false, "Rental not found or already closed.", null);
        }
        LocalDate today = LocalDate.now();
        double lateFee = billingService.calculateLateFee(r.getEndDate(), today);
        double newTotal = r.getBaseAmount() - r.getDiscountAmount() + lateFee;

        rentalDAO.completeRental(rentalId, Date.valueOf(today), lateFee, newTotal);
        vehicleDAO.setStatus(r.getVehicleId(), "Available");

        if (lateFee > 0) {
            paymentDAO.recordPayment(new Payment(rentalId, lateFee, "Cash", "Paid"));
        }

        r.setStatus("Completed");
        r.setActualReturnDate(Date.valueOf(today));
        r.setLateFee(lateFee);
        r.setTotalAmount(newTotal);
        return new BookingResult(true, lateFee > 0
                ? String.format("Returned with a late fee of Rs.%.2f", lateFee)
                : "Returned on time. Thank you!", r);
    }

    /** Extra feature: cancel a booking that hasn't started yet, with refund. */
    public BookingResult cancelBooking(int rentalId) throws SQLException {
        Rental r = rentalDAO.findById(rentalId);
        if (r == null || !"Active".equals(r.getStatus())) {
            return new BookingResult(false, "Rental cannot be cancelled.", null);
        }
        if (!LocalDate.now().isBefore(r.getStartDate().toLocalDate())) {
            return new BookingResult(false, "Cannot cancel after the rental has started.", null);
        }
        rentalDAO.cancelRental(rentalId);
        vehicleDAO.setStatus(r.getVehicleId(), "Available");
        paymentDAO.refund(rentalId);
        return new BookingResult(true, "Booking cancelled and payment refunded.", r);
    }
}
