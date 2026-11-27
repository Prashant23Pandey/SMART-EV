package com.smartev.dto;

import com.smartev.model.StationStatus;

/**
 * Read-only view model for a station card shown in search results, map overlays,
 * and the "Recommended station" panel. Built by the RecommendationService.
 */
public class StationCard {

    private int stationId;
    private String stationName;
    private String location;
    private String address;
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

    public int getStationId() { return stationId; }
    public void setStationId(int stationId) { this.stationId = stationId; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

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
}
