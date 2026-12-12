package com.vrs.model;

public class Payment {
    private int paymentId;
    private int rentalId;
    private double amount;
    private String paymentMode;
    private String status;

    public Payment() {}

    public Payment(int rentalId, double amount, String paymentMode, String status) {
        this.rentalId = rentalId;
        this.amount = amount;
        this.paymentMode = paymentMode;
        this.status = status;
    }

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }
    public int getRentalId() { return rentalId; }
    public void setRentalId(int rentalId) { this.rentalId = rentalId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
