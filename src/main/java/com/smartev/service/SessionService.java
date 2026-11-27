package com.smartev.service;

import com.smartev.exception.InvalidBookingException;
import com.smartev.model.Booking;
import com.smartev.model.Charger;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargingSession;
import com.smartev.model.EnergyRecord;
import com.smartev.model.SessionStatus;
import com.smartev.repository.EnergyRepository;
import com.smartev.repository.SessionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Charging-session lifecycle and energy/cost tracking.
 *
 * Workflow:  SCHEDULED -> ACTIVE -> COMPLETED
 *   start(): marks the charger OCCUPIED and the session ACTIVE.
 *   end():   records energy, computes duration + cost (energy * price),
 *            frees the charger, completes the booking and writes an EnergyRecord.
 */
@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final EnergyRepository energyRepository;
    private final BookingService bookingService;
    private final ChargerService chargerService;

    public SessionService(SessionRepository sessionRepository,
                          EnergyRepository energyRepository,
                          BookingService bookingService,
                          ChargerService chargerService) {
        this.sessionRepository = sessionRepository;
        this.energyRepository = energyRepository;
        this.bookingService = bookingService;
        this.chargerService = chargerService;
    }

    public ChargingSession start(int userId, int bookingId) {
        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) throw new InvalidBookingException("This booking belongs to another user.");

        ChargingSession session = sessionRepository.findByBooking(bookingId)
                .orElseThrow(() -> new InvalidBookingException("No session found for this booking."));
        if (session.getSessionStatus() == SessionStatus.ACTIVE) {
            throw new InvalidBookingException("This session is already active.");
        }
        if (session.getSessionStatus() == SessionStatus.COMPLETED) {
            throw new InvalidBookingException("This session is already completed.");
        }

        session.setStartTime(LocalDateTime.now());
        session.setSessionStatus(SessionStatus.ACTIVE);
        sessionRepository.update(session);

        // Occupy the physical charger while it is in use.
        chargerService.changeStatus(booking.getChargerId(), ChargerStatus.OCCUPIED);
        return session;
    }

    /**
     * End an active session: apply energy consumed, calculate cost and record it.
     * Core business rule (easy to explain in viva): totalCost = energy * pricePerKwh.
     */
    public ChargingSession end(int userId, int bookingId, double energyConsumed) {
        if (energyConsumed < 0) throw new InvalidBookingException("Energy consumed cannot be negative.");

        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) throw new InvalidBookingException("This booking belongs to another user.");

        ChargingSession session = sessionRepository.findByBooking(bookingId)
                .orElseThrow(() -> new InvalidBookingException("No session found for this booking."));
        if (session.getSessionStatus() != SessionStatus.ACTIVE) {
            throw new InvalidBookingException("Only an active session can be ended.");
        }

        Charger charger = chargerService.findById(booking.getChargerId());

        session.setEndTime(LocalDateTime.now());
        session.setEnergyConsumed(energyConsumed);
        session.recalculateDuration();                 // minutes between start and end
        session.calculateCost(charger.getPricePerKwh()); // energy * price
        session.setSessionStatus(SessionStatus.COMPLETED);
        sessionRepository.update(session);

        // Free the charger and complete the booking.
        chargerService.changeStatus(charger.getChargerId(), ChargerStatus.AVAILABLE);
        bookingService.markCompleted(bookingId);

        // Persist an energy record for reports / monitoring (File Handling & Energy modules).
        EnergyRecord record = new EnergyRecord();
        record.setSessionId(session.getSessionId());
        record.setChargerId(charger.getChargerId());
        record.setStationId(booking.getStationId());
        record.setEnergyConsumed(energyConsumed);
        record.setDurationMinutes(session.getChargingDuration());
        record.setCost(session.getTotalCost());
        record.setRecordedAt(LocalDateTime.now());
        energyRepository.save(record);

        return session;
    }

    public Optional<ChargingSession> findActiveByUser(int userId) {
        return sessionRepository.findActiveByUser(userId);
    }

    public ChargingSession findByBooking(int bookingId) {
        return sessionRepository.findByBooking(bookingId).orElse(null);
    }

    public List<ChargingSession> findByUser(int userId) {
        return sessionRepository.findByUser(userId);
    }

    public List<ChargingSession> findAll() {
        return sessionRepository.findAll();
    }

    public List<ChargingSession> findActive() {
        return sessionRepository.findByStatus(SessionStatus.ACTIVE);
    }

    public int countActive() {
        return sessionRepository.countActive();
    }

    public int countActiveByUser(int userId) {
        return sessionRepository.countActiveByUser(userId);
    }
}
