package com.smartev.model;

/**
 * AC (alternating current) charger — slower, onboard-conversion limited.
 * Inheritance + Polymorphism: overrides the charging-time estimate.
 */
public class ACCharger extends Charger {

    /** AC charging is limited by the vehicle's onboard charger (~90% efficient). */
    private static final double EFFICIENCY = 0.90;

    public ACCharger() {
        setChargerType(ChargerType.AC);
    }

    public ACCharger(int stationId, String number, double powerRating,
                     double pricePerKwh, ChargerStatus status) {
        super(stationId, number, ChargerType.AC, powerRating, pricePerKwh, status);
    }

    @Override
    public double estimateChargeMinutes(double energyKwh, double batteryCapacityKwh) {
        // minutes = energy / (power * efficiency) * 60
        return round2((energyKwh / (getPowerRating() * EFFICIENCY)) * 60);
    }

    @Override
    public String describe() {
        return "AC Charger " + getChargerNumber() + " (" + getPowerRating() + " kW)";
    }
}
