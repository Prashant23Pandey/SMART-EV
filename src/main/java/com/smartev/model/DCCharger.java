package com.smartev.model;

/**
 * DC charger (Fast or Rapid) — high power, charges the battery directly.
 * Inheritance + Polymorphism: overrides the charging-time estimate.
 */
public class DCCharger extends Charger {

    /** DC fast/rapid charging tapers, effective efficiency ~95%. */
    private static final double EFFICIENCY = 0.95;

    public DCCharger() {
        setChargerType(ChargerType.DC_FAST);
    }

    public DCCharger(int stationId, String number, ChargerType type, double powerRating,
                     double pricePerKwh, ChargerStatus status) {
        super(stationId, number, type, powerRating, pricePerKwh, status);
    }

    @Override
    public double estimateChargeMinutes(double energyKwh, double batteryCapacityKwh) {
        return round2((energyKwh / (getPowerRating() * EFFICIENCY)) * 60);
    }

    @Override
    public String describe() {
        return getChargerType().label() + " Charger " + getChargerNumber()
                + " (" + getPowerRating() + " kW)";
    }
}
