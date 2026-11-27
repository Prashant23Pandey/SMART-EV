package com.smartev.service;

import com.smartev.model.ChargingSlot;
import com.smartev.repository.SlotRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the bookable time slots for chargers.
 * Slots are one hour long and generated between a station's open/close times.
 */
@Service
public class SlotService {

    private final SlotRepository slotRepository;

    public SlotService(SlotRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    /**
     * Return the hourly slots for a charger on a date, creating any that do not
     * yet exist. Existing bookings are preserved (the "booked" flag is read from DB).
     */
    public List<ChargingSlot> slotsFor(int chargerId, int stationId, LocalDate date,
                                       LocalTime open, LocalTime close) {
        List<ChargingSlot> existing = slotRepository.findByChargerAndDate(chargerId, date);
        if (!existing.isEmpty()) {
            return existing;
        }
        LocalTime start = (open != null) ? open.withMinute(0).withSecond(0).withNano(0) : LocalTime.of(8, 0);
        LocalTime end = (close != null) ? close : LocalTime.of(20, 0);
        List<ChargingSlot> generated = new ArrayList<>();
        while (start.plusHours(1).compareTo(end) <= 0) {
            LocalTime slotEnd = start.plusHours(1);
            generated.add(slotRepository.save(
                    new ChargingSlot(chargerId, stationId, date, start, slotEnd)));
            start = slotEnd;
        }
        return generated;
    }

    public boolean isConflicting(int chargerId, LocalDate date, LocalTime start, LocalTime end) {
        return slotRepository.existsConflicting(chargerId, date, start, end)
                || slotRepository.existsOverlappingBooking(chargerId, date, start, end);
    }

    public ChargingSlot findById(int slotId) {
        return slotRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("Slot not found: " + slotId));
    }

    public boolean claimSlot(int slotId) {
        return slotRepository.claimSlot(slotId);
    }

    public ChargingSlot findOrCreate(int chargerId, int stationId, LocalDate date, LocalTime start, LocalTime end) {
        return slotRepository.findOrCreate(chargerId, stationId, date, start, end)
                .orElseThrow(() -> new IllegalStateException("Could not resolve slot."));
    }

    public void markBooked(int slotId, boolean booked) {
        slotRepository.setBooked(slotId, booked);
    }

    public List<ChargingSlot> findByStationAndDate(int stationId, LocalDate date) {
        return slotRepository.findByStationAndDate(stationId, date);
    }
}
