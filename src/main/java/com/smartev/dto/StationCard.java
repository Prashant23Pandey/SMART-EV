package com.smartev.dto;

import com.smartev.model.StationStatus;

/**
 * Read-only view model for a station card shown in search results, map overlays,
 * and the "Recommended station" panel. Built by the RecommendationService.
 */
public class StationCard {

    private int stationId;
    private String stationName;
    private String operatorName = "Smart EV Network";
    private String location;
    private String address;
    private String locality;
    private String sector;
    private String city;
    private String state = "Delhi NCR";
    private int totalChargers;
    private int availableChargers;
    private String chargerTypes;          // e.g. "AC, DC Fast, DC Rapid"
    private double minPricePerKwh;
    private int estimatedWaitingMinutes;  // smart waiting-time estimate
    private StationStatus status;
    private double score;                 // recommendation score (higher = better)
    private boolean recommended;
    private double latitude = 28.5355;
    private double longitude = 77.3910;
    private double rating = 4.7;
    private String facilities = "Restroom, Cafe, WiFi, EV Lounge";
    private String pricingNotes = "Transparent tariff";
    private double distanceKm = 0.0;
    private String recommendationReason = "";
    private String openingHours = "06:00 - 23:00";
    private boolean favourite;

    // Discovery & Geospatial classification
    private String dataSource = "INTERNAL";
    private String verificationStatus = "VERIFIED";
    private String operationalStatus = "OPERATIONAL";
    private boolean locationVerified = false;
    private boolean operatorVerified = false;
    private boolean chargerDetailsVerified = false;
    private boolean availabilityVerified = false;
    private String verificationSource = "DIRECTORY_RESEARCH";
    private String verificationCategory = "PARTIALLY VERIFIED";
    private String dataType = "PUBLIC_DIRECTORY";
    private double detourKm = 0.0;
    private String distanceProvenance = "UNAVAILABLE"; // "GPS" | "CITY_REFERENCE" | "UNAVAILABLE"
    private String availabilityStatus = "AVAILABLE";
    private String connectorTypes = "CCS-2, Type 2";
    private String chargingSpeed = "Fast (50kW)";
    private double powerKw = 50.0;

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

    public double getDetourKm() { return detourKm; }
    public void setDetourKm(double detourKm) { this.detourKm = detourKm; }

    public String getDistanceProvenance() { return distanceProvenance; }
    public void setDistanceProvenance(String distanceProvenance) { this.distanceProvenance = distanceProvenance; }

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

    public int getTotalChargers() { return totalChargers; }
    public void setTotalChargers(int totalChargers) { this.totalChargers = totalChargers; }

    public int getAvailableChargers() { return availableChargers; }
    public void setAvailableChargers(int availableChargers) { this.availableChargers = availableChargers; }

    public String getChargerTypes() { return chargerTypes; }
    public void setChargerTypes(String chargerTypes) { this.chargerTypes = chargerTypes; }

    public double getMinPricePerKwh() { return minPricePerKwh; }
    public void setMinPricePerKwh(double minPricePerKwh) { this.minPricePerKwh = minPricePerKwh; }

    public int getEstimatedWaitingMinutes() { return estimatedWaitingMinutes; }
    public void setEstimatedWaitingMinutes(int estimatedWaitingMinutes) { this.estimatedWaitingMinutes = estimatedWaitingMinutes; }

    public StationStatus getStatus() { return status; }
    public void setStatus(StationStatus status) { this.status = status; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public boolean isRecommended() { return recommended; }
    public void setRecommended(boolean recommended) { this.recommended = recommended; }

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

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public String getRecommendationReason() { return recommendationReason; }
    public void setRecommendationReason(String recommendationReason) { this.recommendationReason = recommendationReason; }

    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }

    public boolean isFavourite() { return favourite; }
    public void setFavourite(boolean favourite) { this.favourite = favourite; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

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
}
