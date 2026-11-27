package com.smartev.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A bookable time slot for a specific charger on a specific date.
 * Slot availability is what prevents double-booking.
 */
public class ChargingSlot {

    private int slotId;
    private int chargerId;
    private int stationId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean booked;

    public ChargingSlot() {
    }

    public ChargingSlot(int chargerId, int stationId, LocalDate slotDate,
                        LocalTime startTime, LocalTime endTime) {
        this.chargerId = chargerId;
        this.stationId = stationId;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = false;
    }

    /** A slot is bookable only if it is not already booked. */
    public boolean isAvailable() { return !booked; }

    public String getTimeLabel() {
        return startTime + " - " + endTime;
    }

    public int getSlotId() { return slotId; }
    public void setSlotId(int slotId) { this.slotId = slotId; }

    public int getChargerId() { return chargerId; }
    public void setChargerId(int chargerId) { this.chargerId = chargerId; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public LocalDate getSlotDate() { return slotDate; }
    public void setSlotDate(LocalDate slotDate) { this.slotDate = slotDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public boolean isBooked() { return booked; }
    public void setBooked(boolean booked) { this.booked = booked; }
}
