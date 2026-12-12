package com.vrs.model;

import java.sql.Date;

public class Coupon {
    private int couponId;
    private String code;
    private double discountPercent;
    private Date validUntil;
    private boolean active;

    public Coupon() {}

    public Coupon(String code, double discountPercent, Date validUntil, boolean active) {
        this.code = code;
        this.discountPercent = discountPercent;
        this.validUntil = validUntil;
        this.active = active;
    }

    public int getCouponId() { return couponId; }
    public void setCouponId(int couponId) { this.couponId = couponId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }
    public Date getValidUntil() { return validUntil; }
    public void setValidUntil(Date validUntil) { this.validUntil = validUntil; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
