package com.vrs.model;

public class Vehicle {
    private int vehicleId;
    private String vehicleName;
    private String type;
    private double rentPerDay;
    private String status; // Available / Rented / Maintenance

    public Vehicle() {}

    public Vehicle(int vehicleId, String vehicleName, String type, double rentPerDay, String status) {
        this.vehicleId = vehicleId;
        this.vehicleName = vehicleName;
        this.type = type;
        this.rentPerDay = rentPerDay;
        this.status = status;
    }

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }
    public String getVehicleName() { return vehicleName; }
    public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public double getRentPerDay() { return rentPerDay; }
    public void setRentPerDay(double rentPerDay) { this.rentPerDay = rentPerDay; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("[%d] %s (%s) - Rs.%.2f/day - %s", vehicleId, vehicleName, type, rentPerDay, status);
    }
}
