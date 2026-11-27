package com.smartev.model;

import java.time.LocalDateTime;

/**
 * A single energy-consumption reading tied to a session.
 * Used to build energy summaries (today / week / month) and reports.
 */
public class EnergyRecord {

    private int recordId;
    private int sessionId;
    private int chargerId;
    private int stationId;
    private double energyConsumed;   // kWh
    private double durationMinutes;
    private double cost;
    private LocalDateTime recordedAt;

    // display helpers
    private String stationName;
    private String chargerNumber;

    public EnergyRecord() {
    }

    public int getRecordId() { return recordId; }
    public void setRecordId(int recordId) { this.recordId = recordId; }

    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getChargerId() { return chargerId; }
    public void setChargerId(int chargerId) { this.chargerId = chargerId; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public double getEnergyConsumed() { return energyConsumed; }
    public void setEnergyConsumed(double energyConsumed) { this.energyConsumed = energyConsumed; }

    public double getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(double durationMinutes) { this.durationMinutes = durationMinutes; }

    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = cost; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getChargerNumber() { return chargerNumber; }
    public void setChargerNumber(String chargerNumber) { this.chargerNumber = chargerNumber; }
}
