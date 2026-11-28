package com.smartev.controller;

import com.smartev.exception.ChargerUnavailableException;
import com.smartev.exception.InvalidBookingException;
import com.smartev.exception.SlotAlreadyBookedException;
import com.smartev.model.Booking;
import com.smartev.model.Charger;
import com.smartev.model.ChargingSlot;
import com.smartev.model.ChargingStation;
import com.smartev.service.BookingService;
import com.smartev.service.ChargerService;
import com.smartev.service.SlotService;
import com.smartev.service.StationService;
import com.smartev.service.VehicleService;
import com.smartev.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller dedicated to charging slot booking, viewing personal bookings,
 * booking cancellation, and dynamic AJAX slot/charger loading APIs.
 */
@Controller
@RequestMapping("/user")
public class BookingController {

    private static final Logger log = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;
    private final StationService stationService;
    private final ChargerService chargerService;
    private final SlotService slotService;
    private final VehicleService vehicleService;
    private final com.smartev.service.NotificationService notificationService;

    public BookingController(BookingService bookingService,
                             StationService stationService,
                             ChargerService chargerService,
                             SlotService slotService,
                             VehicleService vehicleService,
                             com.smartev.service.NotificationService notificationService) {
        this.bookingService = bookingService;
        this.stationService = stationService;
        this.chargerService = chargerService;
        this.slotService = slotService;
        this.vehicleService = vehicleService;
        this.notificationService = notificationService;
    }

    // ---- Book a slot (Page View) -----------------------------------------
    @GetMapping("/book")
    public String bookForm(@RequestParam(required = false) Integer stationId,
                           @RequestParam(required = false) Integer chargerId,
                           @RequestParam(required = false) String date,
                           HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        LocalDate selectedDate = (date == null || date.isBlank()) ? LocalDate.now() : LocalDate.parse(date);

        List<ChargingStation> stations = stationService.findManaged();
        model.addAttribute("stations", stations);
        model.addAttribute("vehicles", vehicleService.findByUser(userId));
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("stationId", stationId);
        model.addAttribute("chargerId", chargerId);

        if (stationId != null) {
            ChargingStation station = stationService.findById(stationId);
            model.addAttribute("station", station);
            List<Charger> chargers = chargerService.findByStation(stationId);
            model.addAttribute("chargers", chargers);

            if (chargerId != null) {
                // generate/read slots for the chosen charger + date
                List<ChargingSlot> slots = slotService.slotsFor(chargerId, stationId, selectedDate,
                        station.getOpeningTime(), station.getClosingTime());
                model.addAttribute("slots", slots);
            }
        }
        addCurrentUser(model, session);
        return "user/book";
    }

    // ---- Submit Booking --------------------------------------------------
    @PostMapping("/book")
    public String submitBooking(@RequestParam(required = false) Integer chargerId,
                                @RequestParam(required = false) Integer slotId,
                                @RequestParam(required = false) Integer vehicleId,
                                @RequestParam(required = false) String date,
                                @RequestParam(required = false) String startTime,
                                @RequestParam(required = false) String endTime,
                                @RequestParam(required = false) Integer stationId,
                                HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            LocalDate parsedDate = (date != null && !date.isBlank()) ? LocalDate.parse(date) : null;
            LocalTime parsedStart = (startTime != null && !startTime.isBlank()) ? LocalTime.parse(startTime) : null;
            LocalTime parsedEnd = (endTime != null && !endTime.isBlank()) ? LocalTime.parse(endTime) : null;

            int chId = (chargerId != null) ? chargerId : 0;
            int vehId = (vehicleId != null) ? vehicleId : 0;

            Booking b = bookingService.book(userId, vehId, chId, slotId, parsedDate, parsedStart, parsedEnd);
            notificationService.notify(userId, "Booking Confirmed", "Booking #" + b.getBookingId() + " confirmed. Slot secured.", "BOOKING");
            ra.addFlashAttribute("success", "Booking confirmed! Booking #" + b.getBookingId());
            return "redirect:/user/bookings";
        } catch (SlotAlreadyBookedException | InvalidBookingException | ChargerUnavailableException ex) {
            log.warn("Booking validation error: {}", ex.getMessage());
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected booking error", ex);
            ra.addFlashAttribute("error", "Unable to complete booking: " + ex.getMessage());
        }

        // Preserve form parameters so user doesn't lose their selection
        StringBuilder redirectUrl = new StringBuilder("redirect:/user/book?");
        if (stationId != null) redirectUrl.append("stationId=").append(stationId).append("&");
        if (chargerId != null) redirectUrl.append("chargerId=").append(chargerId).append("&");
        if (date != null && !date.isBlank()) redirectUrl.append("date=").append(date);
        return redirectUrl.toString();
    }

    // ---- My bookings -----------------------------------------------------
    @GetMapping("/bookings")
    public String bookings(HttpSession session, Model model) {
        int userId = SessionUtil.currentUserId(session);
        model.addAttribute("bookings", bookingService.findByUser(userId));
        addCurrentUser(model, session);
        return "user/bookings";
    }

    // ---- Cancel booking --------------------------------------------------
    @PostMapping("/bookings/cancel/{id}")
    public String cancelBooking(@PathVariable int id, HttpSession session, RedirectAttributes ra) {
        int userId = SessionUtil.currentUserId(session);
        try {
            bookingService.cancel(userId, id);
            notificationService.notify(userId, "Booking Cancelled", "Booking #" + id + " cancelled. Slot released.", "BOOKING");
            ra.addFlashAttribute("success", "Booking cancelled and slot released.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/bookings";
    }

    // ======================================================================
    //  REST APIs for Dynamic Slot & Charger Loading (AJAX without page reload)
    // ======================================================================

    /**
     * Return list of chargers for a station as JSON.
     */
    @GetMapping("/api/chargers")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getChargersForStation(@RequestParam int stationId) {
        List<Charger> chargers = chargerService.findByStation(stationId);
        List<Map<String, Object>> response = chargers.stream().map(c -> {
            Map<String, Object> map = new HashMap<>();
            map.put("chargerId", c.getChargerId());
            map.put("stationId", c.getStationId());
            map.put("chargerNumber", c.getChargerNumber());
            map.put("chargerType", c.getChargerType().name());
            map.put("typeLabel", c.getChargerType().label());
            map.put("powerRating", c.getPowerRating());
            map.put("pricePerKwh", c.getPricePerKwh());
            map.put("status", c.getStatus().name());
            map.put("available", c.isAvailable());
            return map;
        }).toList();
        return ResponseEntity.ok(response);
    }

    /**
     * Return list of slots for a charger and date as JSON.
     * Generates slots if they do not yet exist.
     */
    @GetMapping("/api/slots")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> getSlotsForCharger(@RequestParam int chargerId,
                                                                        @RequestParam String date) {
        LocalDate selectedDate = (date == null || date.isBlank()) ? LocalDate.now() : LocalDate.parse(date);
        Charger charger = chargerService.findById(chargerId);
        ChargingStation station = stationService.findById(charger.getStationId());

        List<ChargingSlot> slots = slotService.slotsFor(chargerId, station.getStationId(), selectedDate,
                station.getOpeningTime(), station.getClosingTime());

        List<Map<String, Object>> response = slots.stream().map(s -> {
            Map<String, Object> map = new HashMap<>();
            map.put("slotId", s.getSlotId());
            map.put("chargerId", s.getChargerId());
            map.put("stationId", s.getStationId());
            map.put("slotDate", s.getSlotDate().toString());
            map.put("startTime", s.getStartTime().toString());
            map.put("endTime", s.getEndTime().toString());
            map.put("timeLabel", s.getTimeLabel());
            map.put("booked", s.isBooked());
            map.put("available", s.isAvailable());
            return map;
        }).toList();
        return ResponseEntity.ok(response);
    }

    /**
     * Dynamic JSON booking API for seamless AJAX booking.
     */
    @PostMapping("/api/book")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiBook(@RequestParam(required = false) Integer chargerId,
                                                       @RequestParam(required = false) Integer slotId,
                                                       @RequestParam(required = false) Integer vehicleId,
                                                       @RequestParam(required = false) String date,
                                                       @RequestParam(required = false) String startTime,
                                                       @RequestParam(required = false) String endTime,
                                                       HttpSession session) {
        int userId = SessionUtil.currentUserId(session);
        Map<String, Object> result = new HashMap<>();
        try {
            LocalDate parsedDate = (date != null && !date.isBlank()) ? LocalDate.parse(date) : null;
            LocalTime parsedStart = (startTime != null && !startTime.isBlank()) ? LocalTime.parse(startTime) : null;
            LocalTime parsedEnd = (endTime != null && !endTime.isBlank()) ? LocalTime.parse(endTime) : null;

            int chId = (chargerId != null) ? chargerId : 0;
            int vehId = (vehicleId != null) ? vehicleId : 0;

            Booking b = bookingService.book(userId, vehId, chId, slotId, parsedDate, parsedStart, parsedEnd);
            result.put("success", true);
            result.put("bookingId", b.getBookingId());
            result.put("message", "Booking confirmed! Booking #" + b.getBookingId());
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            result.put("success", false);
            result.put("error", ex.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    private void addCurrentUser(Model model, HttpSession session) {
        model.addAttribute("currentUser", SessionUtil.currentUser(session));
    }
}
