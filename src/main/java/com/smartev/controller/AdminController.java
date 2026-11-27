package com.smartev.controller;

import com.smartev.dto.AdminDashboardStats;
import com.smartev.model.Charger;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargerType;
import com.smartev.model.ChargingStation;
import com.smartev.model.Payment;
import com.smartev.model.StationStatus;
import com.smartev.service.BookingService;
import com.smartev.service.ChargerService;
import com.smartev.service.EnergyManagementService;
import com.smartev.service.PaymentService;
import com.smartev.service.RecommendationService;
import com.smartev.service.ReportService;
import com.smartev.service.SessionService;
import com.smartev.service.StationService;
import com.smartev.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.File;
import java.io.IOException;
import java.time.LocalTime;
import java.util.List;

/** All ADMIN pages and actions (guarded by AuthInterceptor + AdminInterceptor). */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final StationService stationService;
    private final ChargerService chargerService;
    private final BookingService bookingService;
    private final SessionService sessionService;
    private final PaymentService paymentService;
    private final EnergyManagementService energyService;
    private final RecommendationService recommendationService;
    private final ReportService reportService;
    private final com.smartev.service.SlotService slotService;
    private final com.smartev.service.ReviewService reviewService;
    private final com.smartev.repository.AuditLogRepository auditLogRepository;
    private final com.smartev.service.StationDiscoveryService stationDiscoveryService;
    private final com.smartev.repository.StationSyncLogRepository syncLogRepository;

    public AdminController(UserService userService, StationService stationService, ChargerService chargerService,
                           BookingService bookingService, SessionService sessionService, PaymentService paymentService,
                           EnergyManagementService energyService, RecommendationService recommendationService,
                           ReportService reportService, com.smartev.service.SlotService slotService,
                           com.smartev.service.ReviewService reviewService,
                           com.smartev.repository.AuditLogRepository auditLogRepository,
                           com.smartev.service.StationDiscoveryService stationDiscoveryService,
                           com.smartev.repository.StationSyncLogRepository syncLogRepository) {
        this.userService = userService;
        this.stationService = stationService;
        this.chargerService = chargerService;
        this.bookingService = bookingService;
        this.sessionService = sessionService;
        this.paymentService = paymentService;
        this.energyService = energyService;
        this.recommendationService = recommendationService;
        this.reportService = reportService;
        this.slotService = slotService;
        this.reviewService = reviewService;
        this.auditLogRepository = auditLogRepository;
        this.stationDiscoveryService = stationDiscoveryService;
        this.syncLogRepository = syncLogRepository;
    }

    // ---- Dashboard -------------------------------------------------------
    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session) {
        AdminDashboardStats stats = new AdminDashboardStats();
        stats.setTotalUsers(userService.countUsers());
        stats.setTotalStations(stationService.count());
        stats.setTotalChargers(chargerService.countAll());
        stats.setAvailableChargers(chargerService.countByStatus(ChargerStatus.AVAILABLE));
        stats.setOccupiedChargers(chargerService.countByStatus(ChargerStatus.OCCUPIED));
        stats.setActiveSessions(sessionService.countActive());
        stats.setTodaysBookings(bookingService.countTodays());
        stats.setTodaysEnergy(energyService.energyToday());
        stats.setTodaysRevenue(paymentService.todaysRevenue());
        stats.setTotalRevenue(paymentService.totalRevenue());

        model.addAttribute("stats", stats);
        model.addAttribute("activeSessions", sessionService.findActive());
        model.addAttribute("byStation", energyService.byStation());
        model.addAttribute("byHour", energyService.byHour());
        model.addAttribute("recentBookings", bookingService.findTodays());
        addCurrentUser(model, session);
        return "admin/dashboard";
    }

    // ---- Manage users ----------------------------------------------------
    @GetMapping("/users")
    public String users(Model model, HttpSession session) {
        model.addAttribute("users", userService.findAll());
        addCurrentUser(model, session);
        return "admin/users";
    }

    @PostMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable int id, RedirectAttributes ra) {
        userService.delete(id);
        ra.addFlashAttribute("success", "User deleted.");
        return "redirect:/admin/users";
    }

    // ---- Manage stations -------------------------------------------------
    @GetMapping("/stations")
    public String stations(@RequestParam(required = false) String city,
                           @RequestParam(required = false) String verification,
                           Model model, HttpSession session) {
        List<ChargingStation> stationList;
        if (city != null && !city.isBlank() && !"ALL".equalsIgnoreCase(city)) {
            stationList = stationService.findByCity(city);
        } else if (verification != null && !verification.isBlank() && !"ALL".equalsIgnoreCase(verification)) {
            stationList = stationService.findByVerificationStatus(verification);
        } else {
            stationList = stationService.findAll();
        }

        model.addAttribute("stations", stationList);
        model.addAttribute("statuses", StationStatus.values());
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedVerification", verification);

        // Regional station counts
        model.addAttribute("totalStations", stationService.count());
        model.addAttribute("delhiCount", stationService.countByCity("Delhi"));
        model.addAttribute("noidaCount", stationService.countByCity("Noida"));
        model.addAttribute("greaterNoidaCount", stationService.countByCity("Greater Noida"));
        model.addAttribute("gurugramCount", stationService.countByCity("Gurugram"));
        model.addAttribute("ghaziabadCount", stationService.countByCity("Ghaziabad"));
        model.addAttribute("faridabadCount", stationService.countByCity("Faridabad"));
        model.addAttribute("unverifiedCount", stationService.countByVerificationStatus("NEEDS_VERIFICATION"));

        // Sync logs
        model.addAttribute("syncLogs", syncLogRepository.findRecent(8));

        addCurrentUser(model, session);
        return "admin/stations";
    }

    @PostMapping("/stations/sync")
    public String syncNcrStations(RedirectAttributes ra) {
        try {
            var stats = stationDiscoveryService.syncNcrStations();
            ra.addFlashAttribute("success", String.format(
                    "Delhi NCR Discovery Sync Completed! Investigated: %s, Verified Imported: %s, Unverified Retained: %s, Duplicates Removed: %s. Total Stations: %s",
                    stats.get("candidatesInvestigated"), stats.get("verifiedImported"),
                    stats.get("unverifiedRetained"), stats.get("duplicatesRemoved"), stats.get("totalStationsNow")));
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error syncing NCR stations: " + e.getMessage());
        }
        return "redirect:/admin/stations";
    }

    @PostMapping("/stations/verify/{id}")
    public String approveStation(@PathVariable int id, RedirectAttributes ra) {
        stationService.verifyStation(id, "VERIFIED", "OPERATIONAL");
        ra.addFlashAttribute("success", "Station #" + id + " has been approved & marked VERIFIED.");
        return "redirect:/admin/stations";
    }

    @PostMapping("/stations/reject/{id}")
    public String rejectStation(@PathVariable int id, RedirectAttributes ra) {
        stationService.verifyStation(id, "REJECTED", "OUT_OF_SERVICE");
        ra.addFlashAttribute("success", "Station #" + id + " has been rejected & deactivated.");
        return "redirect:/admin/stations";
    }

    @PostMapping("/stations/add")
    public String addStation(@RequestParam String stationName,
                             @RequestParam(required = false, defaultValue = "Smart EV Network") String operatorName,
                             @RequestParam String location,
                             @RequestParam(required = false) String city,
                             @RequestParam(required = false) String sector,
                             @RequestParam(required = false) String locality,
                             @RequestParam(required = false) String address,
                             @RequestParam(required = false, defaultValue = "28.5355") double latitude,
                             @RequestParam(required = false, defaultValue = "77.3910") double longitude,
                             @RequestParam(required = false, defaultValue = "4") int totalChargers,
                             @RequestParam(required = false, defaultValue = "CCS-2, Type 2") String connectorTypes,
                             @RequestParam(required = false, defaultValue = "Fast (60kW)") String chargingSpeed,
                             @RequestParam(required = false, defaultValue = "60.0") double powerKw,
                             @RequestParam(required = false, defaultValue = "14.5") double pricePerKwh,
                             @RequestParam(required = false, defaultValue = "07:00 - 23:00") String openingHours,
                             @RequestParam(required = false, defaultValue = "VERIFIED") String verificationStatus,
                             @RequestParam(required = false) String contactNumber,
                             @RequestParam(required = false) String status, RedirectAttributes ra) {
        try {
            ChargingStation st = new ChargingStation();
            st.setStationName(stationName.trim());
            st.setOperatorName(operatorName);
            st.setLocation(location);
            st.setCity(city != null && !city.isBlank() ? city : location);
            st.setSector(sector);
            st.setLocality(locality);
            st.setAddress(address);
            st.setLatitude(latitude);
            st.setLongitude(longitude);
            st.setTotalChargers(totalChargers);
            st.setAvailableChargers(totalChargers);
            st.setConnectorTypes(connectorTypes);
            st.setChargingSpeed(chargingSpeed);
            st.setPowerKw(powerKw);
            st.setPricePerKwh(pricePerKwh);
            st.setOpeningHours(openingHours);
            st.setVerificationStatus(verificationStatus);
            st.setDataSource("INTERNAL");
            st.setContactNumber(contactNumber);
            st.setStatus(status != null ? StationStatus.valueOf(status) : StationStatus.AVAILABLE);

            stationService.save(st);
            ra.addFlashAttribute("success", "Station added successfully.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/stations";
    }

    @PostMapping("/stations/update/{id}")
    public String updateStation(@PathVariable int id,
                                @RequestParam String stationName,
                                @RequestParam(required = false) String operatorName,
                                @RequestParam String location,
                                @RequestParam(required = false) String city,
                                @RequestParam(required = false) String sector,
                                @RequestParam(required = false) String locality,
                                @RequestParam(required = false) String address,
                                @RequestParam double latitude,
                                @RequestParam double longitude,
                                @RequestParam(required = false, defaultValue = "4") int totalChargers,
                                @RequestParam(required = false) String connectorTypes,
                                @RequestParam(required = false) String chargingSpeed,
                                @RequestParam(required = false, defaultValue = "50.0") double powerKw,
                                @RequestParam(required = false, defaultValue = "14.5") double pricePerKwh,
                                @RequestParam(required = false) String openingHours,
                                @RequestParam(required = false) String verificationStatus,
                                @RequestParam(required = false) String contactNumber,
                                @RequestParam String status, RedirectAttributes ra) {
        ChargingStation st = stationService.findById(id);
        st.setStationName(stationName);
        if (operatorName != null) st.setOperatorName(operatorName);
        st.setLocation(location);
        if (city != null) st.setCity(city);
        if (sector != null) st.setSector(sector);
        if (locality != null) st.setLocality(locality);
        st.setAddress(address);
        st.setLatitude(latitude);
        st.setLongitude(longitude);
        st.setTotalChargers(totalChargers);
        if (connectorTypes != null) st.setConnectorTypes(connectorTypes);
        if (chargingSpeed != null) st.setChargingSpeed(chargingSpeed);
        st.setPowerKw(powerKw);
        st.setPricePerKwh(pricePerKwh);
        if (openingHours != null) st.setOpeningHours(openingHours);
        if (verificationStatus != null) st.setVerificationStatus(verificationStatus);
        st.setContactNumber(contactNumber);
        st.setStatus(StationStatus.valueOf(status));

        stationService.update(st);
        ra.addFlashAttribute("success", "Station #" + id + " updated.");
        return "redirect:/admin/stations";
    }

    @PostMapping("/stations/delete/{id}")
    public String deleteStation(@PathVariable int id, RedirectAttributes ra) {
        stationService.delete(id);
        ra.addFlashAttribute("success", "Station deleted.");
        return "redirect:/admin/stations";
    }

    // ---- Manage chargers -------------------------------------------------
    @GetMapping("/chargers")
    public String chargers(Model model, HttpSession session) {
        model.addAttribute("chargers", chargerService.findAll());
        model.addAttribute("stations", stationService.findAll());
        model.addAttribute("types", ChargerType.values());
        model.addAttribute("statuses", ChargerStatus.values());
        addCurrentUser(model, session);
        return "admin/chargers";
    }

    @PostMapping("/chargers/add")
    public String addCharger(@RequestParam int stationId, @RequestParam String chargerNumber,
                             @RequestParam String chargerType, @RequestParam double powerRating,
                             @RequestParam double pricePerKwh, @RequestParam String status, RedirectAttributes ra) {
        try {
            chargerService.create(stationId, chargerNumber, ChargerType.valueOf(chargerType),
                    powerRating, pricePerKwh, ChargerStatus.valueOf(status));
            ra.addFlashAttribute("success", "Charger added.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/chargers";
    }

    @PostMapping("/chargers/status/{id}")
    public String changeChargerStatus(@PathVariable int id, @RequestParam String status, RedirectAttributes ra) {
        chargerService.changeStatus(id, ChargerStatus.valueOf(status));
        ra.addFlashAttribute("success", "Charger status updated.");
        return "redirect:/admin/chargers";
    }

    @PostMapping("/chargers/delete/{id}")
    public String deleteCharger(@PathVariable int id, RedirectAttributes ra) {
        chargerService.delete(id);
        ra.addFlashAttribute("success", "Charger deleted.");
        return "redirect:/admin/chargers";
    }

    // ---- Manage slots (view per station/date) ---------------------------
    @GetMapping("/slots")
    public String slots(@RequestParam(required = false) Integer stationId,
                        @RequestParam(required = false) Integer chargerId,
                        @RequestParam(required = false) String date,
                        Model model, HttpSession session) {
        java.time.LocalDate selectedDate = (date == null || date.isBlank()) ? java.time.LocalDate.now() : java.time.LocalDate.parse(date);
        model.addAttribute("stations", stationService.findAll());
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("stationId", stationId);
        model.addAttribute("chargerId", chargerId);
        if (stationId != null) {
            model.addAttribute("chargers", chargerService.findByStation(stationId));
            if (chargerId != null) {
                ChargingStation st = stationService.findById(stationId);
                model.addAttribute("slots", slotServiceForAdmin(chargerId, stationId, selectedDate, st));
            }
        }
        addCurrentUser(model, session);
        return "admin/slots";
    }

    private List<com.smartev.model.ChargingSlot> slotServiceForAdmin(int chargerId, int stationId,
                                                                     java.time.LocalDate date, ChargingStation st) {
        return slotService.slotsFor(chargerId, stationId, date, st.getOpeningTime(), st.getClosingTime());
    }

    // ---- Manage bookings -------------------------------------------------
    @GetMapping("/bookings")
    public String bookings(Model model, HttpSession session) {
        model.addAttribute("bookings", bookingService.findAll());
        addCurrentUser(model, session);
        return "admin/bookings";
    }

    @PostMapping("/bookings/cancel/{id}")
    public String cancelBooking(@PathVariable int id, RedirectAttributes ra) {
        bookingService.adminCancel(id);
        ra.addFlashAttribute("success", "Booking cancelled and slot released.");
        return "redirect:/admin/bookings";
    }

    // ---- Charging sessions ----------------------------------------------
    @GetMapping("/sessions")
    public String sessions(Model model, HttpSession session) {
        model.addAttribute("sessions", sessionService.findAll());
        addCurrentUser(model, session);
        return "admin/sessions";
    }

    // ---- Energy monitoring ----------------------------------------------
    @GetMapping("/energy")
    public String energy(Model model, HttpSession session) {
        model.addAttribute("today", energyService.energyToday());
        model.addAttribute("week", energyService.energyThisWeek());
        model.addAttribute("month", energyService.energyThisMonth());
        model.addAttribute("byStation", energyService.byStation());
        model.addAttribute("byCharger", energyService.byCharger());
        model.addAttribute("byHour", energyService.byHour());
        model.addAttribute("insights", energyService.insights());
        addCurrentUser(model, session);
        return "admin/energy";
    }

    // ---- Reports + CSV export (File Handling) ---------------------------
    @GetMapping("/reports")
    public String reports(Model model, HttpSession session) {
        model.addAttribute("totalRevenue", paymentService.totalRevenue());
        model.addAttribute("payments", paymentService.findAll());
        addCurrentUser(model, session);
        return "admin/reports";
    }

    @GetMapping("/reports/export")
    public ResponseEntity<Resource> export(@RequestParam String type, RedirectAttributes ra) throws IOException {
        File file = switch (type) {
            case "bookings" -> reportService.exportBookings();
            case "energy" -> reportService.exportEnergy();
            default -> reportService.exportSessions();
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(new FileSystemResource(file));
    }

    @PostMapping("/payments/confirm/{id}")
    public String confirmPayment(@PathVariable int id, RedirectAttributes ra) {
        paymentService.confirm(id);
        ra.addFlashAttribute("success", "Payment marked SUCCESS.");
        return "redirect:/admin/reports";
    }

    // ---- Review Moderation ----------------------------------------------
    @GetMapping("/reviews")
    public String reviews(Model model, HttpSession session) {
        model.addAttribute("reviews", reviewService.findAll());
        addCurrentUser(model, session);
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/status")
    public String moderateReview(@PathVariable int id, @RequestParam String status, RedirectAttributes ra) {
        reviewService.updateStatus(id, status);
        ra.addFlashAttribute("success", "Review status updated to " + status);
        return "redirect:/admin/reviews";
    }

    // ---- Audit Logs -----------------------------------------------------
    @GetMapping("/audit-logs")
    public String auditLogs(Model model, HttpSession session) {
        model.addAttribute("logs", auditLogRepository.findRecent());
        addCurrentUser(model, session);
        return "admin/audit-logs";
    }

    private void addCurrentUser(Model model, HttpSession session) {
        model.addAttribute("currentUser", com.smartev.util.SessionUtil.currentUser(session));
    }
}
