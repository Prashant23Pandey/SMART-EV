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
 * Smart search + recommendation logic for Delhi NCR EV Charging Network.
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

    public List<StationCard> search(String location, String chargerType, Integer minAvailable,
                                    Double maxPrice, String status,
                                    Double userLat, Double userLon, Double maxDistanceKm) {
        return search(location, null, chargerType, minAvailable, maxPrice, status, null, userLat, userLon, maxDistanceKm);
    }

    /**
     * Advanced multi-attribute search across Delhi NCR.
     */
    public List<StationCard> search(String query, String city, String chargerType, Integer minAvailable,
                                    Double maxPrice, String status, String verificationStatus,
                                    Double userLat, Double userLon, Double maxDistanceKm) {
        List<StationCard> cards = new ArrayList<>();
        List<ChargingStation> allStations = stationService.findAll();

        for (ChargingStation st : allStations) {
            List<Charger> chargers = chargerService.findByStation(st.getStationId());
            StationCard card = buildCard(st, chargers, userLat, userLon);

            // ---- Filters ----
            // 1. Keyword search (Name, City, Sector, Locality, Address, Operator)
            if (notBlank(query)) {
                String q = query.trim().toLowerCase();
                boolean matchesKeyword = containsIgnoreCase(card.getStationName(), q)
                        || containsIgnoreCase(card.getCity(), q)
                        || containsIgnoreCase(card.getSector(), q)
                        || containsIgnoreCase(card.getLocality(), q)
                        || containsIgnoreCase(card.getLocation(), q)
                        || containsIgnoreCase(card.getAddress(), q)
                        || containsIgnoreCase(card.getOperatorName(), q);
                if (!matchesKeyword) continue;
            }

            // 2. City filter
            if (notBlank(city) && !city.equalsIgnoreCase("All") && !city.equalsIgnoreCase("All NCR")) {
                String c = city.trim().toLowerCase();
                boolean matchesCity = containsIgnoreCase(card.getCity(), c)
                        || containsIgnoreCase(card.getLocation(), c)
                        || containsIgnoreCase(card.getAddress(), c);
                if (!matchesCity) continue;
            }

            // 3. Charger Technology / Connector type
            if (notBlank(chargerType)) {
                String ct = chargerType.trim().toUpperCase();
                boolean matchesType = card.getChargerTypes().toUpperCase().contains(ct)
                        || (card.getConnectorTypes() != null && card.getConnectorTypes().toUpperCase().contains(ct))
                        || (card.getChargingSpeed() != null && card.getChargingSpeed().toUpperCase().contains(ct));
                boolean matchesInternalChargers = chargers.stream().anyMatch(c ->
                        (c.getConnectorType() != null && c.getConnectorType().toUpperCase().contains(ct))
                        || (c.getChargerType() != null && c.getChargerType().name().contains(ct)));
                if (!matchesType && !matchesInternalChargers) {
                    continue;
                }
            }

            // 4. Min available bays
            if (minAvailable != null && card.getAvailableChargers() < minAvailable) {
                continue;
            }

            // 5. Max tariff (Rs./kWh)
            if (maxPrice != null && card.getMinPricePerKwh() > maxPrice) {
                continue;
            }

            // 6. Operational / Availability Status
            if (notBlank(status)) {
                String stUpper = status.trim().toUpperCase();
                if ("AVAILABLE".equals(stUpper)) {
                    if (card.getAvailableChargers() <= 0 || card.getStatus() == StationStatus.CLOSED) {
                        continue;
                    }
                } else if ("BUSY".equals(stUpper)) {
                    if (card.getAvailableChargers() > 0 || card.getStatus() == StationStatus.CLOSED) {
                        continue;
                    }
                } else if (!card.getStatus().name().equalsIgnoreCase(status)) {
                    continue;
                }
            }

            // 7. Verification Status (VERIFIED vs NEEDS_VERIFICATION)
            if (notBlank(verificationStatus)) {
                if (!verificationStatus.equalsIgnoreCase(card.getVerificationStatus())) {
                    continue;
                }
            }

            // 8. Max Distance Radius (km)
            if (maxDistanceKm != null && card.getDistanceKm() > 0 && card.getDistanceKm() > maxDistanceKm) {
                continue;
            }

            cards.add(card);
        }

        // If user coordinates provided, sort primarily by distance, otherwise by score
        if (userLat != null && userLon != null) {
            cards.sort(Comparator.comparingDouble(StationCard::getDistanceKm));
        } else {
            cards.sort(Comparator.comparingDouble(StationCard::getScore).reversed());
        }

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
        card.setOperatorName(st.getOperatorName());
        card.setLocation(st.getLocation());
        card.setAddress(st.getAddress());
        card.setLocality(st.getLocality());
        card.setSector(st.getSector());
        card.setCity(st.getCity());
        card.setState(st.getState());
        card.setStatus(st.getStatus());
        card.setLatitude(st.getLatitude());
        card.setLongitude(st.getLongitude());
        card.setRating(st.getRating() > 0 ? st.getRating() : 4.7);
        card.setFacilities(st.getFacilities());
        card.setPricingNotes(st.getPricingNotes());
        card.setDataSource(st.getDataSource());
        card.setVerificationStatus(st.getVerificationStatus());
        card.setOperationalStatus(st.getOperationalStatus());
        card.setAvailabilityStatus(st.getAvailabilityStatus());
        card.setConnectorTypes(st.getConnectorTypes());
        card.setChargingSpeed(st.getChargingSpeed());
        card.setPowerKw(st.getPowerKw());
        card.setOpeningHours(st.getOpeningHours() != null ? st.getOpeningHours() : "07:00 - 23:00");
        card.setLocationVerified(st.isLocationVerified());
        card.setOperatorVerified(st.isOperatorVerified());
        card.setChargerDetailsVerified(st.isChargerDetailsVerified());
        card.setAvailabilityVerified(st.isAvailabilityVerified());
        card.setVerificationSource(st.getVerificationSource());
        card.setVerificationCategory(st.getVerificationCategory());
        card.setDataType(st.getDataType());

        // Calculate distance if user coordinates provided
        if (userLat != null && userLon != null && st.getLatitude() != 0 && st.getLongitude() != 0) {
            double dist = haversineKm(userLat, userLon, st.getLatitude(), st.getLongitude());
            card.setDistanceKm(Math.round(dist * 10.0) / 10.0);
        }

        // If internal chargers exist in DB, derive live stats from chargers table
        if (!chargers.isEmpty()) {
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

            card.setTotalChargers(chargers.size());
            card.setAvailableChargers(available);
            card.setMinPricePerKwh(minPrice == Double.MAX_VALUE ? (st.getPricePerKwh() > 0 ? st.getPricePerKwh() : 14.5) : minPrice);
            card.setChargerTypes(types.isEmpty() ? (st.getConnectorTypes() != null ? st.getConnectorTypes() : "CCS-2, Type 2") : String.join(", ", types));
            card.setEstimatedWaitingMinutes(estimateWaiting(available, occupied, chargers.size()));
        } else {
            // External discovery station
            card.setTotalChargers(st.getTotalChargers());
            card.setAvailableChargers(st.getAvailableChargers());
            card.setMinPricePerKwh(st.getPricePerKwh() > 0 ? st.getPricePerKwh() : 14.5);
            card.setChargerTypes(st.getConnectorTypes() != null ? st.getConnectorTypes() : "CCS-2, Type 2");
            int occupied = Math.max(0, st.getTotalChargers() - st.getAvailableChargers());
            card.setEstimatedWaitingMinutes(estimateWaiting(st.getAvailableChargers(), occupied, st.getTotalChargers()));
        }

        card.setScore(score(card));

        // Formulate transparent rationale
        if (card.getAvailableChargers() > 0) {
            card.setRecommendationReason(card.getAvailableChargers() + " bay(s) available now • Lowest rate ₹"
                    + (card.getMinPricePerKwh() > 0 ? card.getMinPricePerKwh() : "14.5") + "/kWh • Rating " + card.getRating() + "★");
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
        if (!card.isVerified()) s -= 15; // Unverified stations penalized in recommendation ranking
        return Math.round(s * 100.0) / 100.0;
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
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
