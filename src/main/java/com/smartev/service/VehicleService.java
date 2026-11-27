package com.smartev.service;

import com.smartev.model.Vehicle;
import com.smartev.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** CRUD business logic for a user's vehicles. */
@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    public List<Vehicle> findByUser(int userId) {
        return vehicleRepository.findByUser(userId);
    }

    public Vehicle findById(int id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));
    }

    public Vehicle add(int userId, String number, String model, double batteryCapacity, String type) {
        String defaultConnector = (type != null && type.equalsIgnoreCase("Bike")) ? "Type 2" : "CCS-2";
        return add(userId, number, model, batteryCapacity, type, defaultConnector, 75.0, 15.0);
    }

    public Vehicle add(int userId, String number, String model, double batteryCapacity, String type,
                       String connectorType, double batteryPct, double avgConsumption) {
        if (number == null || number.isBlank()) throw new IllegalArgumentException("Vehicle number is required.");
        if (batteryCapacity <= 0) throw new IllegalArgumentException("Battery capacity must be greater than 0 kWh.");
        Vehicle v = new Vehicle(userId, number.trim().toUpperCase(), model, batteryCapacity, type,
                connectorType != null ? connectorType : "CCS-2",
                batteryPct > 0 ? batteryPct : 75.0,
                avgConsumption > 0 ? avgConsumption : 15.0);
        vehicleRepository.save(v);
        return v;
    }

    public void update(int userId, int vehicleId, String number, String model, double batteryCapacity, String type,
                       String connectorType, double batteryPct, double avgConsumption) {
        Vehicle v = findById(vehicleId);
        if (v.getUserId() != userId) throw new IllegalArgumentException("You cannot edit this vehicle.");
        v.setVehicleNumber(number.trim().toUpperCase());
        v.setVehicleModel(model);
        v.setBatteryCapacity(batteryCapacity);
        v.setVehicleType(type);
        v.setConnectorType(connectorType != null ? connectorType : "CCS-2");
        v.setCurrentBatteryPct(batteryPct > 0 ? batteryPct : 75.0);
        v.setAvgConsumption(avgConsumption > 0 ? avgConsumption : 15.0);
        vehicleRepository.update(v);
    }

    public void delete(int userId, int vehicleId) {
        vehicleRepository.deleteById(vehicleId, userId);
    }
}
