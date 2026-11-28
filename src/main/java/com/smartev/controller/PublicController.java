package com.smartev.controller;

import com.smartev.dto.StationCard;
import com.smartev.model.Charger;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargingStation;
import com.smartev.model.Review;
import com.smartev.service.ChargerService;
import com.smartev.service.EnergyManagementService;
import com.smartev.service.RecommendationService;
import com.smartev.service.ReviewService;
import com.smartev.service.SessionService;
import com.smartev.service.StationService;
import com.smartev.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Public (no login required) pages: Home, Tactical Map, Route Planner,
 * Stations, Station Details, Sustainability, and Public Geospatial APIs.
 */
@Controller
public class PublicController {

    private final StationService stationService;
    private final ChargerService chargerService;
    private final RecommendationService recommendationService;
    private final SessionService sessionService;
    private final EnergyManagementService energyService;
    private final UserService userService;
    private final ReviewService reviewService;

    public PublicController(StationService stationService,
                            ChargerService chargerService,
                            RecommendationService recommendationService,
                            SessionService sessionService,
                            EnergyManagementService energyService,
                            UserService userService,
                            ReviewService reviewService) {
        this.stationService = stationService;
        this.chargerService = chargerService;
        this.recommendationService = recommendationService;
        this.sessionService = sessionService;
        this.energyService = energyService;
        this.userService = userService;
        this.reviewService = reviewService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<StationCard> allCards = recommendationService.search(null, null, null, null, null);
        int totalChargers = stationService.countTotalChargers();
        int availableChargers = stationService.countAvailableChargers();

        model.addAttribute("totalStations", stationService.count());
        model.addAttribute("availableChargers", availableChargers);
        model.addAttribute("totalChargers", totalChargers);
        model.addAttribute("activeSessions", sessionService.countActive());
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("energyManaged", energyService.energyThisMonth());
        model.addAttribute("stations", allCards);
        model.addAttribute("featuredStations", allCards.stream().limit(3).toList());
        model.addAttribute("recommended", allCards.isEmpty() ? null : allCards.get(0));
        return "home";
    }

    @GetMapping("/map")
    public String mapPage(@RequestParam(required = false) String location,
                          @RequestParam(required = false) String chargerType,
                          @RequestParam(required = false) Double userLat,
                          @RequestParam(required = false) Double userLon,
                          Model model) {
        List<StationCard> cards = recommendationService.search(location, chargerType, null, null, null, userLat, userLon, null);
        model.addAttribute("stations", cards);
        model.addAttribute("totalStations", stationService.count());
        model.addAttribute("availableChargers", chargerService.countByStatus(ChargerStatus.AVAILABLE));
        model.addAttribute("location", location);
        model.addAttribute("chargerType", chargerType);
        return "map";
    }

    @GetMapping("/stations")
    public String stations(@RequestParam(required = false) String location,
                           @RequestParam(required = false) String chargerType,
                           @RequestParam(required = false) Integer minAvailable,
                           @RequestParam(required = false) Double maxPrice,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) String sortBy,
                           @RequestParam(required = false) Double userLat,
                           @RequestParam(required = false) Double userLon,
                           @RequestParam(required = false) Double maxDistance,
                           Model model) {
        List<StationCard> cards = recommendationService.search(location, chargerType, minAvailable, maxPrice, status, userLat, userLon, maxDistance);

        if ("price".equalsIgnoreCase(sortBy)) {
            cards.sort(Comparator.comparingDouble(StationCard::getMinPricePerKwh));
        } else if ("available".equalsIgnoreCase(sortBy)) {
            cards.sort(Comparator.comparingInt(StationCard::getAvailableChargers).reversed());
        } else if ("power".equalsIgnoreCase(sortBy)) {
            cards.sort(Comparator.comparingDouble(StationCard::getPowerKw).reversed());
        } else if ("rating".equalsIgnoreCase(sortBy)) {
            cards.sort(Comparator.comparingDouble(StationCard::getRating).reversed());
        }

        model.addAttribute("stations", cards);
        model.addAttribute("totalStations", stationService.count());
        model.addAttribute("location", location);
        model.addAttribute("chargerType", chargerType);
        model.addAttribute("minAvailable", minAvailable);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("status", status);
        model.addAttribute("sortBy", sortBy);
        return "stations";
    }

    @GetMapping("/stations/{id}")
    public String stationDetails(@PathVariable int id, Model model) {
        ChargingStation station = stationService.findById(id);
        List<Charger> chargers = chargerService.findByStation(id);
        List<Review> reviews = reviewService.findByStation(id);

        int available = 0;
        for (Charger ch : chargers) {
            if (ch.getStatus() == ChargerStatus.AVAILABLE) available++;
        }

        model.addAttribute("station", station);
        model.addAttribute("chargers", chargers);
        model.addAttribute("availableCount", available);
        model.addAttribute("reviews", reviews);
        return "station-details";
    }

    @GetMapping("/route-planner")
    public String routePlanner(Model model) {
        model.addAttribute("stations", stationService.findAll());
        return "route-planner";
    }

    @GetMapping("/sustainability")
    public String sustainability(Model model) {
        double totalKwh = energyService.energyThisMonth();
        double co2SavedKg = Math.round(totalKwh * 0.82 * 10.0) / 10.0;
        model.addAttribute("totalEnergy", totalKwh);
        model.addAttribute("co2SavedKg", co2SavedKg);
        model.addAttribute("treesEquivalent", (int) Math.round(co2SavedKg / 21.0));
        model.addAttribute("byStation", energyService.byStation());
        return "sustainability";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    // ======================================================================
    //  REST APIs for Real-time Leaflet GIS & Route Planning
    // ======================================================================

    @GetMapping({"/api/stations", "/api/map/stations"})
    @ResponseBody
    public ResponseEntity<List<StationCard>> apiStations(@RequestParam(required = false) Double lat,
                                                         @RequestParam(required = false) Double lon,
                                                         @RequestParam(required = false) Double radius,
                                                         @RequestParam(required = false) String query,
                                                         @RequestParam(required = false) String city,
                                                         @RequestParam(required = false) String type,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String verification) {
        List<StationCard> cards = recommendationService.search(query, city, type, null, null, status, verification, lat, lon, radius);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/api/stations/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiStationDetails(@PathVariable int id) {
        ChargingStation st = stationService.findById(id);
        List<Charger> chargers = chargerService.findByStation(id);
        Map<String, Object> res = new HashMap<>();
        res.put("station", st);
        res.put("chargers", chargers);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/api/route-plan")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiRoutePlan(@RequestParam double startLat,
                                                            @RequestParam double startLon,
                                                            @RequestParam double endLat,
                                                            @RequestParam double endLon,
                                                            @RequestParam(defaultValue = "50") double batteryPct,
                                                            @RequestParam(defaultValue = "40.5") double batteryCapacityKwh,
                                                            @RequestParam(defaultValue = "15.0") double consumptionRate,
                                                            @RequestParam(required = false) Double roadDistanceKm,
                                                            @RequestParam(required = false) String connector) {
        Map<String, Object> result = new HashMap<>();
        double straightDistanceKm = RecommendationService.haversineKm(startLat, startLon, endLat, endLon);
        // Use verified road distance if supplied by OSRM, otherwise realistic 1.25x road factor
        double effectiveRoadDistance = (roadDistanceKm != null && roadDistanceKm > 0)
                ? Math.round(roadDistanceKm * 10.0) / 10.0
                : Math.round(straightDistanceKm * 1.25 * 10.0) / 10.0;

        double availableEnergyKwh = Math.round(batteryCapacityKwh * (batteryPct / 100.0) * 10.0) / 10.0;
        double vehicleRangeKm = (consumptionRate > 0)
                ? Math.round(((availableEnergyKwh / consumptionRate) * 100.0) * 10.0) / 10.0
                : 200.0;
        boolean needsCharging = vehicleRangeKm < effectiveRoadDistance;
        double reserveRangeKm = Math.round((vehicleRangeKm - effectiveRoadDistance) * 10.0) / 10.0;

        List<StationCard> allStations = recommendationService.search(null, null, null, null, null);
        List<StationCard> corridorStations = new ArrayList<>();

        for (StationCard sc : allStations) {
            // Connector filter if specified
            if (connector != null && !connector.isBlank() && !connector.equalsIgnoreCase("Any")) {
                String cTypes = (sc.getConnectorTypes() != null ? sc.getConnectorTypes() : "") + " " +
                                (sc.getChargerTypes() != null ? sc.getChargerTypes() : "");
                if (!cTypes.toUpperCase().contains(connector.toUpperCase())) {
                    continue;
                }
            }

            double dFromStart = RecommendationService.haversineKm(startLat, startLon, sc.getLatitude(), sc.getLongitude());
            double dToEnd = RecommendationService.haversineKm(sc.getLatitude(), sc.getLongitude(), endLat, endLon);
            // If station is along the corridor trajectory (detour <= 15 km)
            if ((dFromStart + dToEnd) <= (straightDistanceKm + 15.0)) {
                sc.setDistanceKm(Math.round(dFromStart * 1.25 * 10.0) / 10.0); // Road distance to stop
                corridorStations.add(sc);
            }
        }

        // Sort corridor stops by distance from start
        corridorStations.sort(Comparator.comparingDouble(StationCard::getDistanceKm));

        String statusMessage;
        if (needsCharging) {
            statusMessage = "Charging Stop Required: Route distance (" + effectiveRoadDistance + " km) exceeds battery range ("
                    + vehicleRangeKm + " km) by " + Math.abs(reserveRangeKm) + " km. Recommended stops along your trajectory are listed below.";
        } else {
            statusMessage = "Safe Range Feasible: Destination is within driving range (" + vehicleRangeKm
                    + " km available) with " + reserveRangeKm + " km safety margin remaining. No intermediate stop required.";
        }

        result.put("straightDistanceKm", Math.round(straightDistanceKm * 10.0) / 10.0);
        result.put("totalDistanceKm", effectiveRoadDistance);
        result.put("roadDistanceKm", effectiveRoadDistance);
        result.put("availableEnergyKwh", availableEnergyKwh);
        result.put("availableRangeKm", vehicleRangeKm);
        result.put("needsCharging", needsCharging);
        result.put("reserveRangeKm", reserveRangeKm);
        result.put("message", statusMessage);
        result.put("corridorStations", corridorStations);
        result.put("recommendedStop", corridorStations.isEmpty() ? null : corridorStations.get(0));

        return ResponseEntity.ok(result);
    }
}
