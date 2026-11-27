package com.smartev.service;

import com.smartev.model.Charger;
import com.smartev.model.ChargerFactory;
import com.smartev.model.ChargerStatus;
import com.smartev.model.ChargerType;
import com.smartev.repository.ChargerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** CRUD + status management for chargers. */
@Service
public class ChargerService {

    private final ChargerRepository chargerRepository;

    public ChargerService(ChargerRepository chargerRepository) {
        this.chargerRepository = chargerRepository;
    }

    public List<Charger> findByStation(int stationId) {
        return chargerRepository.findByStation(stationId);
    }

    public List<Charger> findAll() {
        return chargerRepository.findAll();
    }

    public Charger findById(int id) {
        return chargerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Charger not found."));
    }

    public int countAll() {
        return chargerRepository.countAll();
    }

    public int countByStatus(ChargerStatus status) {
        return chargerRepository.countByStatus(status);
    }

    public Charger create(int stationId, String number, ChargerType type,
                          double powerRating, double pricePerKwh, ChargerStatus status) {
        String defaultConnector = (type == ChargerType.AC) ? "Type 2" : "CCS-2";
        return create(stationId, number, type, powerRating, pricePerKwh, status, defaultConnector);
    }

    public Charger create(int stationId, String number, ChargerType type,
                          double powerRating, double pricePerKwh, ChargerStatus status, String connectorType) {
        if (number == null || number.isBlank()) throw new IllegalArgumentException("Charger number is required.");
        if (powerRating <= 0) throw new IllegalArgumentException("Power rating must be greater than 0 kW.");
        if (pricePerKwh < 0) throw new IllegalArgumentException("Price per kWh cannot be negative.");
        Charger ch = ChargerFactory.create(type);
        ch.setStationId(stationId);
        ch.setChargerNumber(number.trim().toUpperCase());
        ch.setChargerType(type);
        ch.setPowerRating(powerRating);
        ch.setPricePerKwh(pricePerKwh);
        ch.setStatus(status == null ? ChargerStatus.AVAILABLE : status);
        ch.setConnectorType(connectorType != null && !connectorType.isBlank() ? connectorType : "CCS-2");
        chargerRepository.save(ch);
        return ch;
    }

    public void update(Charger ch) {
        chargerRepository.update(ch);
    }

    public void changeStatus(int chargerId, ChargerStatus status) {
        chargerRepository.updateStatus(chargerId, status);
    }

    public void delete(int id) {
        chargerRepository.deleteById(id);
    }
}
