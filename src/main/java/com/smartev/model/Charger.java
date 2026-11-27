package com.smartev.model;

/**
 * Base class for a physical charging unit.
 *
 * OOP:
 *  - Abstraction / Inheritance : abstract base, extended by {@link ACCharger}
 *    and {@link DCCharger}.
 *  - Polymorphism : {@link #estimateChargeMinutes(double, double)} is overridden
 *    because AC and DC charging behave differently.
 *  - Encapsulation : private fields + getters/setters.
 */
public abstract class Charger {

    private int chargerId;
    private int stationId;
    private String chargerNumber;   // e.g. "AC-01", "DC-02"
    private ChargerType chargerType;
    private double powerRating;     // kW
    private double pricePerKwh;     // currency per kWh
    private ChargerStatus status;
    private String connectorType = "CCS-2";

    protected Charger() {
    }

    protected Charger(int stationId, String chargerNumber, ChargerType type,
                      double powerRating, double pricePerKwh, ChargerStatus status) {
        this.stationId = stationId;
        this.chargerNumber = chargerNumber;
        this.chargerType = type;
        this.powerRating = powerRating;
        this.pricePerKwh = pricePerKwh;
        this.status = status;
        this.connectorType = (type == ChargerType.AC) ? "Type 2" : "CCS-2";
    }

    protected Charger(int stationId, String chargerNumber, ChargerType type,
                      double powerRating, double pricePerKwh, ChargerStatus status, String connectorType) {
        this(stationId, chargerNumber, type, powerRating, pricePerKwh, status);
        this.connectorType = connectorType;
    }

    /**
     * Estimate how many minutes are needed to add {@code energyKwh} kWh.
     * Subclasses adjust this with their own efficiency factor (polymorphism).
     */
    public abstract double estimateChargeMinutes(double energyKwh, double batteryCapacityKwh);

    /** Short label used in the UI. */
    public abstract String describe();

    /** Cost of consuming the given energy on this charger. */
    public double calculateCost(double energyKwh) {
        return round2(energyKwh * pricePerKwh);
    }

    public boolean isAvailable() {
        return status == ChargerStatus.AVAILABLE;
    }

    protected static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // ---- Encapsulation ----
    public int getChargerId() { return chargerId; }
    public void setChargerId(int chargerId) { this.chargerId = chargerId; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public String getChargerNumber() { return chargerNumber; }
    public void setChargerNumber(String chargerNumber) { this.chargerNumber = chargerNumber; }

    public ChargerType getChargerType() { return chargerType; }
    public void setChargerType(ChargerType chargerType) { this.chargerType = chargerType; }

    public double getPowerRating() { return powerRating; }
    public void setPowerRating(double powerRating) { this.powerRating = powerRating; }

    public double getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(double pricePerKwh) { this.pricePerKwh = pricePerKwh; }

    public ChargerStatus getStatus() { return status; }
    public void setStatus(ChargerStatus status) { this.status = status; }

    public String getConnectorType() { return connectorType; }
    public void setConnectorType(String connectorType) { this.connectorType = connectorType; }
}
