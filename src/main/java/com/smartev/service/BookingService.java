package com.smartev.service;

import com.smartev.exception.ChargerUnavailableException;
import com.smartev.exception.InvalidBookingException;
import com.smartev.exception.SlotAlreadyBookedException;
import com.smartev.model.Booking;
import com.smartev.model.BookingStatus;
import com.smartev.model.Charger;
import com.smartev.model.ChargingSession;
import com.smartev.model.ChargingSlot;
import com.smartev.model.ChargingStation;
import com.smartev.model.SessionStatus;
import com.smartev.repository.BookingRepository;
import com.smartev.repository.SessionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Booking business logic including all the validation rules required by the spec:
 *   - charger must exist and be usable
 *   - slot must not overlap an existing booking on the same charger
 *   - date must not be in the past, start must be before end
 *   - cancelling releases the slot; completing updates statuses
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SessionRepository sessionRepository;
    private final ChargerService chargerService;
    private final StationService stationService;
    private final SlotService slotService;

    public BookingService(BookingRepository bookingRepository,
                          SessionRepository sessionRepository,
                          ChargerService chargerService,
                          StationService stationService,
                          SlotService slotService) {
        this.bookingRepository = bookingRepository;
        this.sessionRepository = sessionRepository;
        this.chargerService = chargerService;
        this.stationService = stationService;
        this.slotService = slotService;
    }

    public synchronized Booking book(int userId, int vehicleId, int chargerId, Integer slotId,
                                     LocalDate date, LocalTime start, LocalTime end) {

        ChargingSlot slot;
        if (slotId != null && slotId > 0) {
            slot = slotService.findById(slotId);
            chargerId = slot.getChargerId();
            date = slot.getSlotDate();
            start = slot.getStartTime();
            end = slot.getEndTime();
        } else {
            // --- Validation -------------------------------------------------
            if (date == null || start == null || end == null) {
                throw new InvalidBookingException("Please select a valid date and time.");
            }
            if (date.isBefore(LocalDate.now())) {
                throw new InvalidBookingException("Booking date cannot be in the past.");
            }
            if (!start.isBefore(end)) {
                throw new InvalidBookingException("Start time must be before end time.");
            }

            Charger ch = chargerService.findById(chargerId);
            ChargingStation st = stationService.findById(ch.getStationId());
            slot = slotService.findOrCreate(chargerId, st.getStationId(), date, start, end);
        }

        if (date.isBefore(LocalDate.now())) {
            throw new InvalidBookingException("Booking date cannot be in the past.");
        }
        if (!start.isBefore(end)) {
            throw new InvalidBookingException("Start time must be before end time.");
        }

        Charger charger = chargerService.findById(chargerId);   // throws if missing
        if (!charger.isAvailable()) {
            throw new ChargerUnavailableException("Charger " + charger.getChargerNumber()
                    + " is currently " + charger.getStatus() + ".");
        }
        ChargingStation station = stationService.findById(charger.getStationId());

        if (slot.isBooked()) {
            throw new SlotAlreadyBookedException("This slot has already been booked. Please choose another time.");
        }

        // Conflict check: same charger, overlapping time, already booked
        if (slotService.isConflicting(chargerId, date, start, end)) {
            throw new SlotAlreadyBookedException("This slot has already been booked. Please choose another time.");
        }

        // --- ATOMIC CLAIM: race-condition prevention in DB ----------------
        boolean claimed = slotService.claimSlot(slot.getSlotId());
        if (!claimed) {
            throw new SlotAlreadyBookedException("This slot was just booked by another user. Please choose another time.");
        }

        // --- Persist booking + session with rollback safety ---------------
        Booking b = new Booking();
        b.setUserId(userId);
        b.setVehicleId(vehicleId);
        b.setStationId(station.getStationId());
        b.setChargerId(chargerId);
        b.setSlotId(slot.getSlotId());
        b.setBookingDate(date);
        b.setStartTime(start);
        b.setEndTime(end);
        b.setStatus(BookingStatus.CONFIRMED);
        b.setCreatedAt(LocalDateTime.now());

        try {
            bookingRepository.save(b);

            // A scheduled session is created so the user can "Start charging" later.
            ChargingSession session = new ChargingSession();
            session.setBookingId(b.getBookingId());
            session.setUserId(userId);
            session.setChargerId(chargerId);
            session.setSessionStatus(SessionStatus.SCHEDULED);
            sessionRepository.save(session);
        } catch (Exception ex) {
            // Revert slot state if booking creation fails
            slotService.markBooked(slot.getSlotId(), false);
            throw ex;
        }

        return b;
    }

    public Booking book(int userId, int vehicleId, int chargerId,
                        LocalDate date, LocalTime start, LocalTime end) {
        return book(userId, vehicleId, chargerId, null, date, start, end);
    }

    public List<Booking> findByUser(int userId) {
        return bookingRepository.findByUser(userId);
    }

    public List<Booking> findAll() {
        return bookingRepository.findAll();
    }

    public List<Booking> findUpcoming(int userId) {
        return bookingRepository.findUpcomingByUser(userId);
    }

    public List<Booking> findTodays() {
        return bookingRepository.findTodays();
    }

    public Booking findById(int id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
    }

    /** Cancel a booking and release its slot (validation rule). */
    public void cancel(int userId, int bookingId) {
        Booking b = findById(bookingId);
        if (b.getUserId() != userId) throw new InvalidBookingException("You cannot cancel this booking.");
        if (!b.isCancellable()) throw new InvalidBookingException("This booking can no longer be cancelled.");
        bookingRepository.updateStatus(bookingId, BookingStatus.CANCELLED);
        slotService.markBooked(b.getSlotId(), false);   // release the slot

        // Cancel the linked scheduled session if it has not started.
        sessionRepository.findByBooking(bookingId).ifPresent(s -> {
            if (s.getSessionStatus() == SessionStatus.SCHEDULED) {
                s.setSessionStatus(SessionStatus.CANCELLED);
                sessionRepository.update(s);
            }
        });
    }

    /** Admin-only cancel of any booking. */
    public void adminCancel(int bookingId) {
        Booking b = findById(bookingId);
        bookingRepository.updateStatus(bookingId, BookingStatus.CANCELLED);
        slotService.markBooked(b.getSlotId(), false);
    }

    public void markCompleted(int bookingId) {
        bookingRepository.updateStatus(bookingId, BookingStatus.COMPLETED);
    }

    public int countByUser(int userId) {
        return bookingRepository.countByUser(userId);
    }

    public int countUpcomingByUser(int userId) {
        return bookingRepository.countUpcomingByUser(userId);
    }

    public int countTodays() {
        return bookingRepository.countTodays();
    }
}
