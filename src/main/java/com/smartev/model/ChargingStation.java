package com.smartev.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A physical charging station with extended Delhi NCR geospatial & discovery fields.
 * Encapsulation POJO.
 */
public class ChargingStation {

    private int stationId;
    private String stationName;
    private String operatorName = "Smart EV Network";
    private String location;        // city / area fallback
    private String address;
    private String locality;
    private String sector;
    private String city;
    private String state = "Delhi NCR";
    private String postalCode;
    private String contactNumber;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private int totalChargers;
    private int availableChargers;  // derived / maintained
    private StationStatus status = StationStatus.AVAILABLE;
    private double latitude = 28.5355;
    private double longitude = 77.3910;
    private double rating = 4.7;
    private String facilities = "Restroom, Cafe, WiFi, EV Lounge";
    private String pricingNotes = "Transparent tariff • No idle fee for 15 mins";

    // Extended NCR & Discovery Metadata
    private String dataSource = "INTERNAL";             // INTERNAL | CANDIDATE_RESEARCH | OPEN_CHARGE_MAP | OPENSTREETMAP
    private String providerStationId;
    private String verificationStatus = "VERIFIED";     // VERIFIED | NEEDS_VERIFICATION | REJECTED
    private String operationalStatus = "OPERATIONAL";   // OPERATIONAL | PARTIALLY_OPERATIONAL | OUT_OF_SERVICE | UNKNOWN
    private boolean locationVerified = false;
    private boolean operatorVerified = false;
    private boolean chargerDetailsVerified = false;
    private boolean availabilityVerified = false;
    private String verificationSource = "DIRECTORY_RESEARCH";
    private String verificationCategory = "PARTIALLY VERIFIED"; // VERIFIED | PARTIALLY VERIFIED | UNVERIFIED | DEMO | INACTIVE
    private String dataType = "PUBLIC_DIRECTORY";              // MANAGED_DEMO | PUBLIC_DIRECTORY | CANDIDATE_UNVERIFIED
    private String availabilityStatus = "AVAILABLE";    // AVAILABLE | BUSY | OCCUPIED | UNKNOWN
    private String connectorTypes = "CCS-2, Type 2";
    private String chargingSpeed = "Fast (50kW)";
    private double powerKw = 50.0;
    private double pricePerKwh = 14.5;
    private String openingHours = "07:00 - 23:00";
    private LocalDateTime lastVerifiedAt = LocalDateTime.now();
    private LocalDateTime lastSyncedAt = LocalDateTime.now();
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ChargingStation() {
    }

    /** Utilization percentage = occupied / total * 100 (used by dashboards). */
    public double getUtilization() {
        if (totalChargers == 0) return 0;
        int occupied = totalChargers - availableChargers;
        return Math.round((occupied * 10000.0) / totalChargers) / 100.0;
    }

    public boolean isOpen() { return status != StationStatus.CLOSED; }

    public boolean isManaged() {
        return dataSource == null || "INTERNAL".equalsIgnoreCase(dataSource);
    }

    public boolean isVerified() {
        return "VERIFIED".equalsIgnoreCase(verificationCategory) || "VERIFIED".equalsIgnoreCase(verificationStatus);
    }

    public boolean isLocationVerified() { return locationVerified; }
    public void setLocationVerified(boolean locationVerified) { this.locationVerified = locationVerified; }

    public boolean isOperatorVerified() { return operatorVerified; }
    public void setOperatorVerified(boolean operatorVerified) { this.operatorVerified = operatorVerified; }

    public boolean isChargerDetailsVerified() { return chargerDetailsVerified; }
    public void setChargerDetailsVerified(boolean chargerDetailsVerified) { this.chargerDetailsVerified = chargerDetailsVerified; }

    public boolean isAvailabilityVerified() { return availabilityVerified; }
    public void setAvailabilityVerified(boolean availabilityVerified) { this.availabilityVerified = availabilityVerified; }

    public String getVerificationSource() { return verificationSource; }
    public void setVerificationSource(String verificationSource) { this.verificationSource = verificationSource; }

    public String getVerificationCategory() { return verificationCategory; }
    public void setVerificationCategory(String verificationCategory) { this.verificationCategory = verificationCategory; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    // Getters and Setters
    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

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

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public String getProviderStationId() { return providerStationId; }
    public void setProviderStationId(String providerStationId) { this.providerStationId = providerStationId; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }

    public String getOperationalStatus() { return operationalStatus; }
    public void setOperationalStatus(String operationalStatus) { this.operationalStatus = operationalStatus; }

    public String getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(String availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public String getConnectorTypes() { return connectorTypes; }
    public void setConnectorTypes(String connectorTypes) { this.connectorTypes = connectorTypes; }

    public String getChargingSpeed() { return chargingSpeed; }
    public void setChargingSpeed(String chargingSpeed) { this.chargingSpeed = chargingSpeed; }

    public double getPowerKw() { return powerKw; }
    public void setPowerKw(double powerKw) { this.powerKw = powerKw; }

    public double getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(double pricePerKwh) { this.pricePerKwh = pricePerKwh; }

    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }

    public LocalDateTime getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(LocalDateTime lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }

    public LocalDateTime getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(LocalDateTime lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
