package com.smartev.config;

import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargerType;
import com.smartev.model.ChargingStation;
import com.smartev.model.StationStatus;
import com.smartev.model.User;
import com.smartev.model.Vehicle;
import com.smartev.repository.UserRepository;
import com.smartev.repository.VehicleRepository;
import com.smartev.service.ChargerService;
import com.smartev.service.NotificationService;
import com.smartev.service.ReviewService;
import com.smartev.service.StationService;
import com.smartev.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

/**
 * Seeds demo data on first run so the app is immediately usable for a demo/viva.
 * Only runs when the users table is empty, so it never duplicates on restart.
 * Passwords are hashed through UserService (never plain text in the DB).
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final UserService userService;
    private final StationService stationService;
    private final ChargerService chargerService;
    private final ReviewService reviewService;
    private final NotificationService notificationService;

    public DataSeeder(UserRepository userRepository, VehicleRepository vehicleRepository,
                      UserService userService, StationService stationService,
                      ChargerService chargerService, ReviewService reviewService,
                      NotificationService notificationService) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.userService = userService;
        this.stationService = stationService;
        this.chargerService = chargerService;
        this.reviewService = reviewService;
        this.notificationService = notificationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.findAll().isEmpty()) {
            return; // already seeded
        }
        log.info("Seeding demo data for Smart EV Charging Platform...");

        // ---- Users ------------------------------------------------------
        User admin = userService.createAdmin("Station Admin", "admin@smartev.com", "admin123", "9000000000");
        User rahul = userService.register("Rahul Sharma", "rahul@smartev.com", "user123", "9812345678");
        User priya = userService.register("Priya Verma", "priya@smartev.com", "user123", "9876543210");

        // ---- Vehicles ---------------------------------------------------
        vehicleRepository.save(new Vehicle(rahul.getUserId(), "TS09EV1234", "Tata Nexon EV Max", 40.5, "Car", "CCS-2", 68.0, 15.2));
        vehicleRepository.save(new Vehicle(rahul.getUserId(), "TS09EV9999", "Ola S1 Pro Gen 2", 4.0, "Bike", "Type 2", 85.0, 3.8));
        vehicleRepository.save(new Vehicle(priya.getUserId(), "KA01EV5678", "MG ZS EV Long Range", 50.3, "Car", "CCS-2", 45.0, 16.5));

        // ---- Station 1: NIET Smart EV Charging Station — Noida ----------
        ChargingStation s1 = stationService.create("NIET Smart EV Charging Station",
                "Noida", "Plot 19, Knowledge Park II, Greater Noida", "0120-4567890",
                LocalTime.of(7, 0), LocalTime.of(23, 0), StationStatus.AVAILABLE,
                28.4635, 77.4915, 4.8, "Cafeteria, Campus WiFi, Student Lounge, Restrooms",
                "Educational corridor discount • 15 min grace period");
        chargerService.create(s1.getStationId(), "AC-01", ChargerType.AC, 7.4, 11.0, ChargerStatus.AVAILABLE, "Type 2");
        chargerService.create(s1.getStationId(), "AC-02", ChargerType.AC, 11.0, 12.0, ChargerStatus.AVAILABLE, "Type 2");
        chargerService.create(s1.getStationId(), "DC-01", ChargerType.DC_FAST, 50.0, 14.5, ChargerStatus.AVAILABLE, "CCS-2");
        chargerService.create(s1.getStationId(), "DC-02", ChargerType.DC_RAPID, 120.0, 18.0, ChargerStatus.OCCUPIED, "CCS-2");

        // ---- Station 2: GreenHub Central — Delhi ------------------------
        ChargingStation s2 = stationService.create("GreenHub Central",
                "Delhi", "Outer Circle, Connaught Place, New Delhi", "011-23456789",
                LocalTime.of(6, 0), LocalTime.of(23, 59), StationStatus.AVAILABLE,
                28.6315, 77.2167, 4.9, "Solar Canopy, Premium EV Lounge, Fast Food, 24/7 Security",
                "Off-peak solar credit available • Validated parking");
        chargerService.create(s2.getStationId(), "AC-01", ChargerType.AC, 7.4, 11.5, ChargerStatus.AVAILABLE, "Type 2");
        chargerService.create(s2.getStationId(), "DC-01", ChargerType.DC_FAST, 60.0, 15.0, ChargerStatus.AVAILABLE, "CCS-2");
        chargerService.create(s2.getStationId(), "DC-02", ChargerType.DC_RAPID, 150.0, 19.5, ChargerStatus.AVAILABLE, "CCS-2");

        // ---- Station 3: VoltWay Express — Gurugram -----------------------
        ChargingStation s3 = stationService.create("VoltWay Express",
                "Gurugram", "Sector 29 Leisure Valley, Gurugram", "0124-9876543",
                LocalTime.of(7, 0), LocalTime.of(22, 0), StationStatus.BUSY,
                28.4695, 77.0655, 4.6, "Coffee Shop, Shaded Bays, Tire Air & Water",
                "Commercial fleet accepted • Instant slot reservation");
        chargerService.create(s3.getStationId(), "DC-01", ChargerType.DC_FAST, 50.0, 15.5, ChargerStatus.OCCUPIED, "CCS-2");
        chargerService.create(s3.getStationId(), "DC-02", ChargerType.DC_RAPID, 120.0, 19.0, ChargerStatus.OCCUPIED, "CCS-2");

        // ---- Station 4: EcoCharge Aerocity Hub — Delhi ------------------
        ChargingStation s4 = stationService.create("EcoCharge Aerocity Hub",
                "Delhi", "Hospitality District, IGI Airport T3 Road, Delhi", "011-88990011",
                LocalTime.of(0, 0), LocalTime.of(23, 59), StationStatus.AVAILABLE,
                28.5562, 77.1200, 4.9, "Airport Transfer Lounge, 24/7 Dining, Ultra-fast Bays",
                "Dynamic green power grid • High turnover corridor");
        chargerService.create(s4.getStationId(), "DC-01", ChargerType.DC_RAPID, 150.0, 20.0, ChargerStatus.AVAILABLE, "CCS-2");
        chargerService.create(s4.getStationId(), "DC-02", ChargerType.DC_RAPID, 180.0, 22.0, ChargerStatus.AVAILABLE, "CCS-2");

        // ---- Station 5: CyberGrid HyperCharge — Sector 62 Noida ---------
        ChargingStation s5 = stationService.create("CyberGrid HyperCharge",
                "Noida", "Electronic City Metro Station, Sector 62, Noida", "0120-7788990",
                LocalTime.of(6, 30), LocalTime.of(23, 0), StationStatus.AVAILABLE,
                28.6280, 77.3649, 4.7, "Metro Connectivity, ATM, Convenience Store",
                "Commuter discount between 11 AM - 4 PM");
        chargerService.create(s5.getStationId(), "AC-01", ChargerType.AC, 11.0, 11.0, ChargerStatus.AVAILABLE, "Type 2");
        chargerService.create(s5.getStationId(), "DC-01", ChargerType.DC_FAST, 60.0, 15.0, ChargerStatus.AVAILABLE, "CCS-2");

        // ---- Station 6: Highway Expressway Hub — Manesar -----------------
        ChargingStation s6 = stationService.create("Highway SuperCharge Hub",
                "Manesar", "KM 44, Delhi-Jaipur NH48 Expressway, Manesar", "0124-4455667",
                LocalTime.of(0, 0), LocalTime.of(23, 59), StationStatus.AVAILABLE,
                28.3588, 76.9405, 4.8, "Highway Food Court, Truck/Bus Bays, Rest Area",
                "Long-distance intercity corridor • 24/7 emergency support");
        chargerService.create(s6.getStationId(), "DC-01", ChargerType.DC_RAPID, 120.0, 18.0, ChargerStatus.AVAILABLE, "CCS-2");
        chargerService.create(s6.getStationId(), "DC-02", ChargerType.DC_RAPID, 150.0, 19.5, ChargerStatus.AVAILABLE, "CCS-2");

        // ---- Reviews ----------------------------------------------------
        reviewService.addReview(s1.getStationId(), rahul.getUserId(), "Rahul Sharma", 5, "Excellent charging speed! The 50kW DC fast charger took my Nexon EV from 20% to 80% in 45 minutes.");
        reviewService.addReview(s1.getStationId(), priya.getUserId(), "Priya Verma", 4, "Clean campus station with reliable power supply. Cafe is right next door.");
        reviewService.addReview(s2.getStationId(), rahul.getUserId(), "Rahul Sharma", 5, "Central location at CP. Best 150kW rapid charger in Delhi NCR.");
        reviewService.addReview(s3.getStationId(), priya.getUserId(), "Priya Verma", 4, "Busy during evening peak hours, but the queue management worked seamlessly.");

        // ---- Notifications ----------------------------------------------
        notificationService.notify(rahul.getUserId(), "Welcome to Smart EV Platform", "Your Tata Nexon EV has been registered. Discover fast chargers near you.", "SYSTEM");
        notificationService.notify(rahul.getUserId(), "Grid Telemetry Active", "All regional stations are reporting nominal operational statuses.", "SYSTEM");
        notificationService.notify(priya.getUserId(), "Welcome to Smart EV Platform", "Explore live availability on the interactive tactical map.", "SYSTEM");

        log.info("Demo data seeded successfully with 6 tactical stations. Admin: admin@smartev.com/admin123 | User: rahul@smartev.com/user123");
    }
}
