package com.vrs.util;

import com.vrs.model.Customer;
import com.vrs.model.Rental;
import com.vrs.model.Vehicle;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Extra feature: writes a plain-text receipt/invoice for a completed booking to /receipts. */
public class ReceiptGenerator {

    public static String generate(Rental r, Customer c, Vehicle v) {
        try {
            Files.createDirectories(Paths.get("receipts"));
            String fileName = "receipts/receipt_rental_" + r.getRentalId() + ".txt";
            StringBuilder sb = new StringBuilder();
            sb.append("========================================\n");
            sb.append("        VEHICLE RENTAL SYSTEM RECEIPT\n");
            sb.append("========================================\n");
            sb.append("Rental ID     : ").append(r.getRentalId()).append("\n");
            sb.append("Customer      : ").append(c.getName()).append(" (").append(c.getUsername()).append(")\n");
            sb.append("Vehicle       : ").append(v.getVehicleName()).append(" [").append(v.getType()).append("]\n");
            sb.append("Start Date    : ").append(r.getStartDate()).append("\n");
            sb.append("End Date      : ").append(r.getEndDate()).append("\n");
            if (r.getActualReturnDate() != null)
                sb.append("Returned On   : ").append(r.getActualReturnDate()).append("\n");
            sb.append("----------------------------------------\n");
            sb.append(String.format("Base Amount   : Rs.%.2f%n", r.getBaseAmount()));
            sb.append(String.format("Discount      : -Rs.%.2f", r.getDiscountAmount()));
            if (r.getCouponCode() != null) sb.append("  (").append(r.getCouponCode()).append(")");
            sb.append("\n");
            sb.append(String.format("Late Fee      : +Rs.%.2f%n", r.getLateFee()));
            sb.append("----------------------------------------\n");
            sb.append(String.format("TOTAL PAID    : Rs.%.2f%n", r.getTotalAmount()));
            sb.append("========================================\n");
            sb.append("        Thank you for choosing us!\n");
            sb.append("========================================\n");

            try (FileWriter fw = new FileWriter(fileName)) {
                fw.write(sb.toString());
            }
            return fileName;
        } catch (IOException e) {
            throw new RuntimeException("Could not write receipt", e);
        }
    }
}
