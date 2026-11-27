package com.smartev.controller;

import com.smartev.dto.StationCard;
import com.smartev.dto.UserDashboardStats;
import com.smartev.model.Booking;
import com.smartev.model.Charger;
import com.smartev.model.ChargingSession;
import com.smartev.model.ChargingStation;
import com.smartev.model.Payment;
import com.smartev.model.PaymentMethod;
import com.smartev.model.User;
import com.smartev.model.Vehicle;
import com.smartev.service.BookingService;
import com.smartev.service.ChargerService;
import com.smartev.service.EnergyManagementService;
import com.smartev.service.FavouriteService;
import com.smartev.service.InvoicePdfService;
import com.smartev.service.NotificationService;
import com.smartev.service.PaymentService;
import com.smartev.service.RecommendationService;
import com.smartev.service.ReviewService;
import com.smartev.service.SessionService;
import com.smartev.service.SlotService;
import com.smartev.service.StationService;
import com.smartev.service.UserService;
import com.smartev.service.VehicleService;
import com.smartev.service.WaitlistService;
import com.smartev.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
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

import java.util.List;

/** All USER-role pages and actions (guarded by AuthInterceptor). */
@Controller
@RequestMapping("/user")
public class UserController {

    private final UserService userService;
    private final VehicleService vehicleService;
    private final StationService stationService;
    private final ChargerService chargerService;
    private final SlotService slotService;
    private final BookingService bookingService;
    private final SessionService sessionService;
    private final PaymentService paymentService;
    private final RecommendationService recommendationService;
    private final EnergyManagementService energyService;
    private final InvoicePdfService invoicePdfService;
    private final ReviewService reviewService;
    private final WaitlistService waitlistService;
    private final FavouriteService favouriteService;
    private final NotificationService notificationService;

    public UserController(UserService userService,
                          VehicleService vehicleService,
                          StationService stationService,
                          ChargerService chargerService,
                          SlotService slotService,
                          BookingService bookingService,
                          SessionService sessionService,
                          PaymentService paymentService,
                          RecommendationService recommendationService,
                          EnergyManagementService energyService,
                          InvoicePdfService invoicePdfService,
                          ReviewService reviewService,
                          WaitlistService waitlistService,
                          FavouriteService favouriteService,
                          NotificationService notificationService) {
        this.userService = userService;
        this.vehicleService = vehicleService;
        this.stationService = stationService;
        this.chargerService = chargerService;
        this.slotService = slotService;
        this.bookingService = bookingService;
        this.sessionService = sessionService;
        this.paymentService = paymentService;
        this.recommendationService = recommendationService;
        this.energyService = energyService;
        this.invoicePdfService = invoicePdfService;
        this.reviewService = reviewService;
        this.waitlistService = waitlistService;
        this.favouriteService = favouriteService;
        this.notificationService = notificationService;
    }

    // ---- Dashboard -------------------------------------------------------
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        UserDashboardStats stats = new UserDashboardStats();
        stats.setTotalBookings(bookingService.countByUser(userId));
        stats.setUpcomingBookings(bookingService.countUpcomingByUser(userId));
        stats.setActiveSessions(sessionService.countActiveByUser(userId));
        double userKwh = energyService.energyByUser(userId);
        stats.setTotalEnergyConsumed(userKwh);
        stats.setTotalAmountSpent(energyService.costByUser(userId));

        double co2Saved = Math.round(userKwh * 0.82 * 10.0) / 10.0;

        model.addAttribute("stats", stats);
        model.addAttribute("co2Saved", co2Saved);
        model.addAttribute("upcoming", bookingService.findUpcoming(userId));
        model.addAttribute("recentSessions", sessionService.findByUser(userId).stream().limit(5).toList());
        model.addAttribute("vehicles", vehicleService.findByUser(userId));
        model.addAttribute("notifications", notificationService.findByUser(userId));
        model.addAttribute("unreadNotifs", notificationService.countUnread(userId));
        model.addAttribute("waitlist", waitlistService.findByUser(userId));
        model.addAttribute("recommended", recommendationService.topRecommendation());
        addCurrentUser(model, session);
        return "user/dashboard";
    }

    // ---- Vehicles & Range Estimator -------------------------------------
    @GetMapping("/vehicles")
    public String vehicles(HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        List<Vehicle> userVehicles = vehicleService.findByUser(userId);
        model.addAttribute("vehicles", userVehicles);
        model.addAttribute("primaryVehicle", userVehicles.isEmpty() ? null : userVehicles.get(0));
        addCurrentUser(model, session);
        return "user/vehicles";
    }

    @PostMapping("/vehicles/add")
    public String addVehicle(@RequestParam String vehicleNumber,
                             @RequestParam String vehicleModel,
                             @RequestParam double batteryCapacity,
                             @RequestParam String vehicleType,
                             @RequestParam(defaultValue = "CCS-2") String connectorType,
                             @RequestParam(defaultValue = "75.0") double currentBatteryPct,
                             @RequestParam(defaultValue = "15.0") double avgConsumption,
                             HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            vehicleService.add(userId, vehicleNumber, vehicleModel, batteryCapacity, vehicleType,
                    connectorType, currentBatteryPct, avgConsumption);
            ra.addFlashAttribute("success", "Vehicle " + vehicleNumber + " registered successfully.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/vehicles";
    }

    @PostMapping("/vehicles/delete/{id}")
    public String deleteVehicle(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        vehicleService.delete(userId, id);
        ra.addFlashAttribute("success", "Vehicle removed.");
        return "redirect:/user/vehicles";
    }

    // ---- Find station ----------------------------------------------------
    @GetMapping("/find-station")
    public String findStation(@RequestParam(required = false) String location,
                              @RequestParam(required = false) String chargerType,
                              @RequestParam(required = false) Integer minAvailable,
                              @RequestParam(required = false) Double maxPrice,
                              Model model, HttpSession session) {
        List<StationCard> cards = recommendationService.search(location, chargerType, minAvailable, maxPrice, null);
        model.addAttribute("stations", cards);
        model.addAttribute("location", location);
        model.addAttribute("chargerType", chargerType);
        model.addAttribute("minAvailable", minAvailable);
        model.addAttribute("maxPrice", maxPrice);
        addCurrentUser(model, session);
        return "user/find-station";
    }

    // ---- Active charging session ----------------------------------------
    @GetMapping("/session")
    public String activeSession(HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        model.addAttribute("activeSession", sessionService.findActiveByUser(userId).orElse(null));
        model.addAttribute("bookings", bookingService.findByUser(userId));
        addCurrentUser(model, session);
        return "user/session";
    }

    @PostMapping("/session/start")
    public String startSession(@RequestParam int bookingId, HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            sessionService.start(userId, bookingId);
            notificationService.notify(userId, "Charging Session Active", "Your EV charging has initiated.", "SESSION");
            ra.addFlashAttribute("success", "Charging session started.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/session";
    }

    @PostMapping("/session/end")
    public String endSession(@RequestParam int bookingId, @RequestParam double energyConsumed,
                             HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            ChargingSession s = sessionService.end(userId, bookingId, energyConsumed);
            notificationService.notify(userId, "Charging Complete", "Dispensed " + s.getEnergyConsumed() + " kWh. Ready for settlement.", "SESSION");
            ra.addFlashAttribute("success", "Charging ended successfully. Total Cost: ₹ " + s.getTotalCost());
            return "redirect:/user/payment/" + bookingId;
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/user/session";
        }
    }

    // ---- Charging history ------------------------------------------------
    @GetMapping("/history")
    public String history(HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        double totalKwh = energyService.energyByUser(userId);
        model.addAttribute("sessions", sessionService.findByUser(userId));
        model.addAttribute("totalEnergy", totalKwh);
        model.addAttribute("totalCost", energyService.costByUser(userId));
        model.addAttribute("co2Saved", Math.round(totalKwh * 0.82 * 10.0) / 10.0);
        addCurrentUser(model, session);
        return "user/history";
    }

    // ---- Payment & invoice ----------------------------------------------
    @GetMapping("/payment/{bookingId}")
    public String paymentForm(@PathVariable int bookingId, HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) return "redirect:/user/bookings";
        model.addAttribute("booking", booking);
        model.addAttribute("chargingSession", sessionService.findByBooking(bookingId));
        model.addAttribute("existingPayment", paymentService.findByBooking(bookingId).orElse(null));
        model.addAttribute("methods", PaymentMethod.values());
        addCurrentUser(model, session);
        return "user/payment";
    }

    @PostMapping("/payment/{bookingId}")
    public String pay(@PathVariable int bookingId, @RequestParam String paymentMethod,
                      HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            String msg = paymentService.pay(userId, bookingId, PaymentMethod.valueOf(paymentMethod));
            notificationService.notify(userId, "Payment Successful", "Payment completed via " + paymentMethod + ".", "PAYMENT");
            ra.addFlashAttribute("success", msg);
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/invoice/" + bookingId;
    }

    @GetMapping("/invoice/{bookingId}")
    public String invoice(@PathVariable int bookingId, HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) return "redirect:/user/bookings";
        Payment payment = paymentService.findByBooking(bookingId).orElse(null);
        model.addAttribute("booking", booking);
        model.addAttribute("station", stationService.findById(booking.getStationId()));
        model.addAttribute("charger", chargerService.findById(booking.getChargerId()));
        model.addAttribute("chargingSession", sessionService.findByBooking(bookingId));
        model.addAttribute("payment", payment);
        addCurrentUser(model, session);
        return "user/invoice";
    }

    @GetMapping("/invoice/{bookingId}/download")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable int bookingId, HttpSession session) {
        int userId = SessionUtil.currentUserId(session);
        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) return ResponseEntity.status(403).build();

        ChargingStation station = stationService.findById(booking.getStationId());
        Charger charger = chargerService.findById(booking.getChargerId());
        ChargingSession chSession = sessionService.findByBooking(bookingId);
        Payment payment = paymentService.findByBooking(bookingId).orElse(null);
        User user = userService.getById(userId);

        byte[] pdf = invoicePdfService.generateInvoicePdf(booking, station, charger, chSession, payment, user);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Invoice-SEV-" + bookingId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    // ---- Reviews, Waitlist & Notifications -------------------------------
    @PostMapping("/reviews/add")
    public String addReview(@RequestParam int stationId,
                            @RequestParam int rating,
                            @RequestParam String comment,
                            HttpSession session, RedirectAttributes ra) {
        User user = SessionUtil.currentUser(session);
        try {
            reviewService.addReview(stationId, user.getUserId(), user.getName(), rating, comment);
            ra.addFlashAttribute("success", "Review submitted. Thank you for your feedback!");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stations/" + stationId;
    }

    @PostMapping("/waitlist/join/{stationId}")
    public String joinWaitlist(@PathVariable int stationId, HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            waitlistService.joinQueue(stationId, userId, null);
            notificationService.notify(userId, "Joined Virtual Waitlist", "You have entered the virtual charging queue.", "WAITLIST");
            ra.addFlashAttribute("success", "Joined virtual waitlist queue. We will notify you when a bay frees up.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stations/" + stationId;
    }

    @GetMapping("/notifications/mark-read/{id}")
    public String markNotificationRead(@PathVariable int id, HttpSession session) {
        notificationService.markRead(id);
        return "redirect:/user/dashboard";
    }

    // ---- Profile ---------------------------------------------------------
    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        addCurrentUser(model, session);
        model.addAttribute("vehicles", vehicleService.findByUser(SessionUtil.currentUserId(session)));
        return "user/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam String name, @RequestParam String phone,
                                @RequestParam(required = false) String newPassword,
                                HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            userService.updateProfile(userId, name, phone, newPassword);
            User refreshed = userService.getById(userId);
            session.setAttribute(com.smartev.config.AuthInterceptor.SESSION_USER, refreshed);
            ra.addFlashAttribute("success", "Profile updated.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/profile";
    }

    private void addCurrentUser(Model model, HttpSession session) {
        model.addAttribute("currentUser", SessionUtil.currentUser(session));
    }
}
