package com.smartev.model;

import java.time.LocalTime;

/**
 * A physical charging station with a set of chargers. Encapsulation POJO.
 */
public class ChargingStation {

    private int stationId;
    private String stationName;
    private String location;        // city / area
    private String address;
    private String contactNumber;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private int totalChargers;
    private int availableChargers;  // derived / maintained
    private StationStatus status;
    private double latitude = 28.5355;
    private double longitude = 77.3910;
    private double rating = 4.7;
    private String facilities = "Restroom, Cafe, WiFi, EV Lounge";
    private String pricingNotes = "Transparent tariff • No idle fee for 15 mins";

    public ChargingStation() {
    }

    /** Utilization percentage = occupied / total * 100 (used by dashboards). */
    public double getUtilization() {
        if (totalChargers == 0) return 0;
        int occupied = totalChargers - availableChargers;
        return Math.round((occupied * 10000.0) / totalChargers) / 100.0;
    }

    public boolean isOpen() { return status != StationStatus.CLOSED; }

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    public LocalTime getOpeningTime() { return openingTime; }
    public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }

    public LocalTime getClosingTime() { return closingTime; }
    public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }

    public int getTotalChargers() { return totalChargers; }
    public void setTotalChargers(int totalChargers) { this.totalChargers = totalChargers; }

    public int getAvailableChargers() { return availableChargers; }
    public void setAvailableChargers(int availableChargers) { this.availableChargers = availableChargers; }

    public StationStatus getStatus() { return status; }
    public void setStatus(StationStatus status) { this.status = status; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public String getFacilities() { return facilities; }
    public void setFacilities(String facilities) { this.facilities = facilities; }

    public String getPricingNotes() { return pricingNotes; }
    public void setPricingNotes(String pricingNotes) { this.pricingNotes = pricingNotes; }
}
