package com.smartev.service;

import com.smartev.dto.StationCard;
import com.smartev.model.Charger;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargingStation;
import com.smartev.model.StationStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Smart search + recommendation logic — plain, explainable Java.
 * Calculates real-time distance (Haversine formula), availability scores,
 * waiting time estimates, and provides transparent recommendation rationale.
 */
@Service
public class RecommendationService {

    private final StationService stationService;
    private final ChargerService chargerService;

    public RecommendationService(StationService stationService, ChargerService chargerService) {
        this.stationService = stationService;
        this.chargerService = chargerService;
    }

    public List<StationCard> search(String location, String chargerType, Integer minAvailable,
                                    Double maxPrice, String status) {
        return search(location, chargerType, minAvailable, maxPrice, status, null, null, null);
    }

    /**
     * Advanced search with optional user coordinates (lat, lon) and max radius.
     */
    public List<StationCard> search(String location, String chargerType, Integer minAvailable,
                                    Double maxPrice, String status,
                                    Double userLat, Double userLon, Double maxDistanceKm) {
        List<StationCard> cards = new ArrayList<>();
        for (ChargingStation st : stationService.findAll()) {
            List<Charger> chargers = chargerService.findByStation(st.getStationId());
            StationCard card = buildCard(st, chargers, userLat, userLon);

            // ---- Filters ----
            if (notBlank(location) && !containsIgnoreCase(card.getLocation(), location)
                    && !containsIgnoreCase(card.getStationName(), location)
                    && !containsIgnoreCase(card.getAddress(), location)) {
                continue;
            }
            if (notBlank(chargerType)) {
                String ct = chargerType.trim().toUpperCase();
                boolean matchesType = card.getChargerTypes().toUpperCase().contains(ct);
                boolean matchesConnector = chargers.stream().anyMatch(c ->
                        c.getConnectorType() != null && c.getConnectorType().toUpperCase().contains(ct));
                if (!matchesType && !matchesConnector) {
                    continue;
                }
            }
            if (minAvailable != null && card.getAvailableChargers() < minAvailable) {
                continue;
            }
            if (maxPrice != null && card.getMinPricePerKwh() > maxPrice) {
                continue;
            }
            if (notBlank(status) && !card.getStatus().name().equalsIgnoreCase(status)) {
                continue;
            }
            if (maxDistanceKm != null && card.getDistanceKm() > 0 && card.getDistanceKm() > maxDistanceKm) {
                continue;
            }

            cards.add(card);
        }

        // Sort by recommendation score (best first) and flag the top one.
        cards.sort(Comparator.comparingDouble(StationCard::getScore).reversed());
        if (!cards.isEmpty()) {
            cards.get(0).setRecommended(true);
        }
        return cards;
    }

    /** The single best station right now (used on home page + user dashboard). */
    public StationCard topRecommendation() {
        List<StationCard> all = search(null, null, null, null, null);
        return all.isEmpty() ? null : all.get(0);
    }

    private StationCard buildCard(ChargingStation st, List<Charger> chargers, Double userLat, Double userLon) {
        StationCard card = new StationCard();
        card.setStationId(st.getStationId());
        card.setStationName(st.getStationName());
        card.setLocation(st.getLocation());
        card.setAddress(st.getAddress());
        card.setStatus(st.getStatus());
        card.setTotalChargers(chargers.size());
        card.setLatitude(st.getLatitude());
        card.setLongitude(st.getLongitude());
        card.setRating(st.getRating() > 0 ? st.getRating() : 4.7);
        card.setFacilities(st.getFacilities());
        card.setPricingNotes(st.getPricingNotes());

        if (st.getOpeningTime() != null && st.getClosingTime() != null) {
            card.setOpeningHours(st.getOpeningTime() + " - " + st.getClosingTime());
        }

        // Calculate distance if user coordinates provided
        if (userLat != null && userLon != null && st.getLatitude() != 0 && st.getLongitude() != 0) {
            double dist = haversineKm(userLat, userLon, st.getLatitude(), st.getLongitude());
            card.setDistanceKm(Math.round(dist * 10.0) / 10.0);
        }

        int available = 0;
        int occupied = 0;
        double minPrice = Double.MAX_VALUE;
        Set<String> types = new LinkedHashSet<>();
        Set<String> connectors = new LinkedHashSet<>();

        for (Charger ch : chargers) {
            if (ch.getStatus() == ChargerStatus.AVAILABLE) available++;
            if (ch.getStatus() == ChargerStatus.OCCUPIED) occupied++;
            if (ch.getPricePerKwh() < minPrice) minPrice = ch.getPricePerKwh();
            types.add(ch.getChargerType().label());
            if (ch.getConnectorType() != null && !ch.getConnectorType().isBlank()) {
                connectors.add(ch.getConnectorType());
            }
        }

        card.setAvailableChargers(available);
        card.setMinPricePerKwh(minPrice == Double.MAX_VALUE ? 0 : minPrice);
        card.setChargerTypes(types.isEmpty() ? "None" : String.join(", ", types));
        card.setEstimatedWaitingMinutes(estimateWaiting(available, occupied, chargers.size()));
        card.setScore(score(card));

        // Formulate transparent rationale
        if (available > 0) {
            card.setRecommendationReason(available + " bay(s) available now • Lowest rate Rs. "
                    + (card.getMinPricePerKwh() > 0 ? card.getMinPricePerKwh() : "12.0") + "/kWh • Rating " + card.getRating() + "★");
        } else {
            card.setRecommendationReason("Estimated wait: " + card.getEstimatedWaitingMinutes() + " mins • Queue waitlist available");
        }

        return card;
    }

    private int estimateWaiting(int available, int occupied, int total) {
        if (available > 0) return 0;
        if (total == 0) return 0;
        int blocks = (int) Math.ceil((double) occupied / total);
        return blocks * 30;
    }

    /**
     * Score calculation rewards availability, high rating, and open status,
     * penalising high tariff and long waiting times.
     */
    private double score(StationCard card) {
        double s = 0;
        s += card.getAvailableChargers() * 12.0;
        s += card.getRating() * 4.0;
        s -= card.getMinPricePerKwh() * 0.4;
        s -= card.getEstimatedWaitingMinutes() * 0.25;
        if (card.getDistanceKm() > 0) {
            s -= Math.min(card.getDistanceKm() * 0.5, 20.0);
        }
        if (card.getStatus() == StationStatus.AVAILABLE) s += 8;
        if (card.getStatus() == StationStatus.CLOSED || card.getStatus() == StationStatus.MAINTENANCE) s -= 50;
        return Math.round(s * 100.0) / 100.0;
    }

    /**
     * Haversine formula to compute distance in km between two geo coordinates.
     */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0; // Earth radius in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private boolean notBlank(String s) { return s != null && !s.isBlank(); }

    private boolean containsIgnoreCase(String haystack, String needle) {
        return haystack != null && needle != null && haystack.toLowerCase().contains(needle.toLowerCase());
    }
}
