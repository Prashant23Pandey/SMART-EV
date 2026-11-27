package com.smartev.model;

import java.time.LocalDateTime;

/**
 * Queue/Waitlist entry when a charging station is fully occupied.
 */
public class WaitlistEntry {

    private int waitlistId;
    private int stationId;
    private int userId;
    private Integer vehicleId;
    private int queuePosition;
    private String status;      // WAITING, NOTIFIED, COMPLETED, CANCELLED
    private LocalDateTime createdAt;
    private String stationName; // joined for presentation

    public WaitlistEntry() {
        this.createdAt = LocalDateTime.now();
    }

    public WaitlistEntry(int stationId, int userId, Integer vehicleId, int queuePosition, String status) {
        this.stationId = stationId;
        this.userId = userId;
        this.vehicleId = vehicleId;
        this.queuePosition = queuePosition;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public int getWaitlistId() { return waitlistId; }
    public void setWaitlistId(int waitlistId) { this.waitlistId = waitlistId; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public Integer getVehicleId() { return vehicleId; }
    public void setVehicleId(Integer vehicleId) { this.vehicleId = vehicleId; }

    public int getQueuePosition() { return queuePosition; }
    public void setQueuePosition(int queuePosition) { this.queuePosition = queuePosition; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
}
