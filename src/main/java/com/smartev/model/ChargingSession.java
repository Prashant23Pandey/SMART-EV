package com.smartev.model;

import java.time.LocalDateTime;

/**
 * A charging session records the actual energy transfer for a booking.
 *
 * Core energy/cost logic lives here so it is easy to explain in a viva:
 *   chargingDuration (minutes) = between startTime and endTime
 *   totalCost               = energyConsumed * pricePerKwh
 */
public class ChargingSession {

    private int sessionId;
    private int bookingId;
    private int userId;
    private int chargerId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double energyConsumed;      // kWh
    private double chargingDuration;    // minutes
    private double totalCost;
    private SessionStatus sessionStatus;

    // Display helpers (from joins)
    private String stationName;
    private String chargerNumber;
    private String userName;
    private double pricePerKwh;

    public ChargingSession() {
    }

    /** Recompute duration (minutes) from start/end timestamps. */
    public void recalculateDuration() {
        if (startTime != null && endTime != null) {
            chargingDuration = java.time.Duration.between(startTime, endTime).toMinutes();
        }
    }

    /** Core business rule: cost = energy * price, rounded to 2 decimals. */
    public void calculateCost(double pricePerKwh) {
        this.pricePerKwh = pricePerKwh;
        this.totalCost = Math.round(energyConsumed * pricePerKwh * 100.0) / 100.0;
    }

    public boolean isActive() { return sessionStatus == SessionStatus.ACTIVE; }

    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getChargerId() { return chargerId; }
    public void setChargerId(int chargerId) { this.chargerId = chargerId; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public double getEnergyConsumed() { return energyConsumed; }
    public void setEnergyConsumed(double energyConsumed) { this.energyConsumed = energyConsumed; }

    public double getChargingDuration() { return chargingDuration; }
    public void setChargingDuration(double chargingDuration) { this.chargingDuration = chargingDuration; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }

    public SessionStatus getSessionStatus() { return sessionStatus; }
    public void setSessionStatus(SessionStatus sessionStatus) { this.sessionStatus = sessionStatus; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getChargerNumber() { return chargerNumber; }
    public void setChargerNumber(String chargerNumber) { this.chargerNumber = chargerNumber; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public double getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(double pricePerKwh) { this.pricePerKwh = pricePerKwh; }
}
