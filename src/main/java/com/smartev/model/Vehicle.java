package com.smartev.model;

/**
 * An electric vehicle owned by a user. Plain POJO demonstrating encapsulation.
 */
public class Vehicle {

    private int vehicleId;
    private int userId;
    private String vehicleNumber;   // registration plate
    private String vehicleModel;
    private double batteryCapacity; // kWh
    private String vehicleType;     // Car / Bike / Bus etc.
    private String connectorType = "CCS-2";
    private double currentBatteryPct = 75.0; // %
    private double avgConsumption = 15.0;   // kWh/100km

    public Vehicle() {
    }

    public Vehicle(int userId, String vehicleNumber, String vehicleModel,
                   double batteryCapacity, String vehicleType) {
        this.userId = userId;
        this.vehicleNumber = vehicleNumber;
        this.vehicleModel = vehicleModel;
        this.batteryCapacity = batteryCapacity;
        this.vehicleType = vehicleType;
        this.connectorType = (vehicleType != null && vehicleType.equalsIgnoreCase("Bike")) ? "Type 2" : "CCS-2";
    }

    public Vehicle(int userId, String vehicleNumber, String vehicleModel,
                   double batteryCapacity, String vehicleType, String connectorType,
                   double currentBatteryPct, double avgConsumption) {
        this(userId, vehicleNumber, vehicleModel, batteryCapacity, vehicleType);
        this.connectorType = connectorType;
        this.currentBatteryPct = currentBatteryPct;
        this.avgConsumption = avgConsumption;
    }

    /** Calculate driving range in km based on battery capacity, current battery %, and consumption rate. */
    public double getEstimatedRangeKm() {
        if (avgConsumption <= 0) return 0;
        double availableEnergy = batteryCapacity * (currentBatteryPct / 100.0);
        return Math.round((availableEnergy / avgConsumption) * 1000.0) / 10.0;
    }

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }

    public double getBatteryCapacity() { return batteryCapacity; }
    public void setBatteryCapacity(double batteryCapacity) { this.batteryCapacity = batteryCapacity; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public String getConnectorType() { return connectorType; }
    public void setConnectorType(String connectorType) { this.connectorType = connectorType; }

    public double getCurrentBatteryPct() { return currentBatteryPct; }
    public void setCurrentBatteryPct(double currentBatteryPct) { this.currentBatteryPct = currentBatteryPct; }

    public double getAvgConsumption() { return avgConsumption; }
    public void setAvgConsumption(double avgConsumption) { this.avgConsumption = avgConsumption; }
}
