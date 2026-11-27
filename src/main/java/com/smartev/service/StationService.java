package com.smartev.service;

import com.smartev.model.ChargingStation;
import com.smartev.model.StationStatus;
import com.smartev.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

/** CRUD + lookup business logic for charging stations. */
@Service
public class StationService {

    private final StationRepository stationRepository;

    public StationService(StationRepository stationRepository) {
        this.stationRepository = stationRepository;
    }

    public List<ChargingStation> findAll() {
        return stationRepository.findAll();
    }

    public ChargingStation findById(int id) {
        return stationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Station not found."));
    }

    public int count() {
        return stationRepository.countAll();
    }

    public ChargingStation create(String name, String location, String address, String contact,
                                  LocalTime open, LocalTime close, StationStatus status) {
        return create(name, location, address, contact, open, close, status, 28.5355, 77.3910, 4.7,
                "Restroom, Cafe, WiFi, EV Lounge", "Transparent tariff");
    }

    public ChargingStation create(String name, String location, String address, String contact,
                                  LocalTime open, LocalTime close, StationStatus status,
                                  double latitude, double longitude, double rating,
                                  String facilities, String pricingNotes) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Station name is required.");
        ChargingStation st = new ChargingStation();
        st.setStationName(name.trim());
        st.setLocation(location);
        st.setAddress(address);
        st.setContactNumber(contact);
        st.setOpeningTime(open);
        st.setClosingTime(close);
        st.setTotalChargers(0);
        st.setStatus(status == null ? StationStatus.AVAILABLE : status);
        st.setLatitude(latitude);
        st.setLongitude(longitude);
        st.setRating(rating > 0 ? rating : 4.7);
        st.setFacilities(facilities != null ? facilities : "Restroom, Cafe, WiFi, EV Lounge");
        st.setPricingNotes(pricingNotes != null ? pricingNotes : "Transparent tariff");
        stationRepository.save(st);
        return st;
    }

    public void update(ChargingStation st) {
        stationRepository.update(st);
    }

    public void updateStatus(int stationId, StationStatus status) {
        ChargingStation st = findById(stationId);
        st.setStatus(status);
        stationRepository.update(st);
    }

    public void delete(int id) {
        stationRepository.deleteById(id);
    }
}
