package com.smartev.service;

import com.smartev.model.ChargingStation;
import com.smartev.model.StationStatus;
import com.smartev.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** CRUD + lookup business logic for charging stations with full Delhi NCR support. */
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
                .orElseThrow(() -> new IllegalArgumentException("Station not found with id: " + id));
    }

    public Optional<ChargingStation> findByProviderStationId(String providerId) {
        return stationRepository.findByProviderStationId(providerId);
    }

    public List<ChargingStation> findDuplicates(String name, double lat, double lon) {
        return stationRepository.findDuplicates(name, lat, lon);
    }

    public List<ChargingStation> findByCity(String city) {
        return stationRepository.findByCity(city);
    }

    public List<ChargingStation> findByVerificationStatus(String status) {
        return stationRepository.findByVerificationStatus(status);
    }

    public int count() {
        return stationRepository.countAll();
    }

    public int countTotalChargers() {
        return stationRepository.countTotalChargers();
    }

    public int countAvailableChargers() {
        return stationRepository.countAvailableChargers();
    }

    public int countByCity(String city) {
        return stationRepository.countByCity(city);
    }

    public int countByVerificationStatus(String status) {
        return stationRepository.countByVerificationStatus(status);
    }

    public int countByVerificationCategory(String category) {
        return stationRepository.countByVerificationCategory(category);
    }

    public int countVerified() {
        return countByVerificationCategory("VERIFIED");
    }

    public int countPartiallyVerified() {
        return countByVerificationCategory("PARTIALLY VERIFIED");
    }

    public int countUnverified() {
        return countByVerificationCategory("UNVERIFIED");
    }

    public int countDemo() {
        return countByVerificationCategory("DEMO");
    }

    public int countLiveAvailabilityConfirmed() {
        return stationRepository.countLiveAvailabilityConfirmed();
    }

    public int countOperationalChargers() {
        return stationRepository.countOperationalChargers();
    }

    public List<ChargingStation> findManaged() {
        return stationRepository.findManaged();
    }

    public ChargingStation save(ChargingStation st) {
        if (st.getStationName() == null || st.getStationName().isBlank()) {
            throw new IllegalArgumentException("Station name is required.");
        }
        if (st.getStationId() > 0) {
            stationRepository.update(st);
            return st;
        } else {
            stationRepository.save(st);
            return st;
        }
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
        ChargingStation st = new ChargingStation();
        st.setStationName(name.trim());
        st.setLocation(location);
        st.setAddress(address);
        st.setCity(location);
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
        st.setDataSource("INTERNAL");
        st.setVerificationStatus("VERIFIED");
        st.setOperationalStatus("OPERATIONAL");
        st.setAvailabilityStatus("AVAILABLE");
        st.setLocationVerified(true);
        st.setOperatorVerified(true);
        st.setChargerDetailsVerified(true);
        st.setAvailabilityVerified(true);
        st.setVerificationSource("MANAGED_FACILITY");
        st.setVerificationCategory("DEMO");
        st.setDataType("MANAGED_DEMO");
        st.setLastVerifiedAt(LocalDateTime.now());
        stationRepository.save(st);
        return st;
    }

    public ChargingStation createNcrStation(String name, String operator, String city, String sector,
                                            String locality, String address, double lat, double lon,
                                            int totalChargers, int availableChargers, String connectorTypes,
                                            String speed, double powerKw, double pricePerKwh,
                                            String hours, String dataSource, String providerId,
                                            String verificationStatus, String operationalStatus,
                                            String facilities, String pricingNotes, double rating) {
        return createNcrStation(name, operator, city, sector, locality, address, lat, lon,
                totalChargers, availableChargers, connectorTypes, speed, powerKw, pricePerKwh,
                hours, dataSource, providerId, verificationStatus, operationalStatus,
                facilities, pricingNotes, rating,
                "VERIFIED".equalsIgnoreCase(verificationStatus),
                "VERIFIED".equalsIgnoreCase(verificationStatus),
                "VERIFIED".equalsIgnoreCase(verificationStatus),
                false,
                "DIRECTORY_RESEARCH",
                "VERIFIED".equalsIgnoreCase(verificationStatus) ? "VERIFIED" : "UNVERIFIED",
                "PUBLIC_DIRECTORY");
    }

    public ChargingStation createNcrStation(String name, String operator, String city, String sector,
                                            String locality, String address, double lat, double lon,
                                            int totalChargers, int availableChargers, String connectorTypes,
                                            String speed, double powerKw, double pricePerKwh,
                                            String hours, String dataSource, String providerId,
                                            String verificationStatus, String operationalStatus,
                                            String facilities, String pricingNotes, double rating,
                                            boolean locationVerified, boolean operatorVerified,
                                            boolean chargerDetailsVerified, boolean availabilityVerified,
                                            String verificationSource, String verificationCategory,
                                            String dataType) {
        ChargingStation st = new ChargingStation();
        st.setStationName(name.trim());
        st.setOperatorName(operator != null ? operator : "Smart EV Network");
        st.setCity(city);
        st.setSector(sector);
        st.setLocality(locality);
        st.setLocation(city + (sector != null && !sector.isBlank() ? " " + sector : ""));
        st.setAddress(address);
        st.setLatitude(lat);
        st.setLongitude(lon);
        st.setTotalChargers(totalChargers);
        st.setAvailableChargers(availableChargers);
        st.setConnectorTypes(connectorTypes != null ? connectorTypes : "CCS-2, Type 2");
        st.setChargingSpeed(speed != null ? speed : "Fast (50kW)");
        st.setPowerKw(powerKw > 0 ? powerKw : 50.0);
        st.setPricePerKwh(pricePerKwh > 0 ? pricePerKwh : 14.5);
        st.setOpeningHours(hours != null ? hours : "07:00 - 23:00");
        st.setDataSource(dataSource != null ? dataSource : "CANDIDATE_RESEARCH");
        st.setProviderStationId(providerId);
        st.setVerificationStatus(verificationStatus != null ? verificationStatus : "VERIFIED");
        st.setOperationalStatus(operationalStatus != null ? operationalStatus : "OPERATIONAL");
        st.setAvailabilityStatus(availableChargers > 0 ? "AVAILABLE" : (totalChargers > 0 ? "BUSY" : "AVAILABLE"));
        st.setRating(rating > 0 ? rating : 4.7);
        st.setFacilities(facilities != null ? facilities : "Restroom, Cafe, WiFi, EV Lounge");
        st.setPricingNotes(pricingNotes != null ? pricingNotes : "Transparent tariff");
        st.setStatus(availableChargers > 0 ? StationStatus.AVAILABLE : StationStatus.BUSY);
        st.setLocationVerified(locationVerified);
        st.setOperatorVerified(operatorVerified);
        st.setChargerDetailsVerified(chargerDetailsVerified);
        st.setAvailabilityVerified(availabilityVerified);
        st.setVerificationSource(verificationSource != null ? verificationSource : "DIRECTORY_RESEARCH");
        st.setVerificationCategory(verificationCategory != null ? verificationCategory : "PARTIALLY VERIFIED");
        st.setDataType(dataType != null ? dataType : "PUBLIC_DIRECTORY");
        st.setLastVerifiedAt(LocalDateTime.now());
        st.setLastSyncedAt(LocalDateTime.now());

        stationRepository.save(st);
        return st;
    }

    public void update(ChargingStation st) {
        st.setUpdatedAt(LocalDateTime.now());
        stationRepository.update(st);
    }

    public void verifyStation(int stationId, String verificationStatus, String operationalStatus) {
        stationRepository.updateVerification(stationId, verificationStatus, operationalStatus);
    }

    public void updateStatus(int stationId, StationStatus status) {
        ChargingStation st = findById(stationId);
        st.setStatus(status);
        st.setAvailabilityStatus(status.name());
        stationRepository.update(st);
    }

    public void delete(int id) {
        stationRepository.deleteById(id);
    }
}
