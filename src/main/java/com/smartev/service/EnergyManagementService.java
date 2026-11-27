package com.smartev.service;

import com.smartev.dto.EnergySummary;
import com.smartev.repository.EnergyRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Basic, explainable energy-management analytics built on SQL aggregation.
 * Produces the summaries and the plain-English "insights" shown to the admin.
 */
@Service
public class EnergyManagementService {

    private final EnergyRepository energyRepository;

    public EnergyManagementService(EnergyRepository energyRepository) {
        this.energyRepository = energyRepository;
    }

    public double energyToday() {
        return round(energyRepository.sumEnergySinceDays(0));
    }

    public double energyThisWeek() {
        return round(energyRepository.sumEnergySinceDays(7));
    }

    public double energyThisMonth() {
        return round(energyRepository.sumEnergySinceDays(30));
    }

    public double energyByUser(int userId) {
        return round(energyRepository.sumEnergyByUser(userId));
    }

    public double costByUser(int userId) {
        return round(energyRepository.sumCostByUser(userId));
    }

    public List<EnergySummary> byStation() {
        return energyRepository.sumByStation();
    }

    public List<EnergySummary> byCharger() {
        return energyRepository.sumByCharger();
    }

    public List<EnergySummary> byHour() {
        return energyRepository.sumByHour();
    }

    /**
     * Generate simple human-readable recommendations from the aggregated data.
     * Rule-based only — no machine learning.
     */
    public List<String> insights() {
        List<String> insights = new ArrayList<>();

        // Heavily used chargers
        List<EnergySummary> chargers = byCharger();
        if (!chargers.isEmpty()) {
            EnergySummary top = chargers.get(0);
            if (top.getEnergyKwh() > 0) {
                insights.add("Charger " + top.getLabel() + " is the most heavily used ("
                        + round(top.getEnergyKwh()) + " kWh delivered).");
            }
        }

        // Peak usage period
        List<EnergySummary> hours = byHour();
        EnergySummary peak = hours.stream()
                .max((a, b) -> Double.compare(a.getEnergyKwh(), b.getEnergyKwh()))
                .orElse(null);
        if (peak != null && peak.getEnergyKwh() > 0) {
            insights.add("Peak usage is around " + formatHour(peak.getLabel())
                    + ". Consider adding another charger during this period.");
        }

        // Station utilization / energy
        List<EnergySummary> stations = byStation();
        if (!stations.isEmpty() && stations.get(0).getEnergyKwh() > 0) {
            EnergySummary s = stations.get(0);
            insights.add(s.getLabel() + " leads energy delivery with "
                    + round(s.getEnergyKwh()) + " kWh across " + s.getSessionCount() + " session(s).");
        }

        if (insights.isEmpty()) {
            insights.add("No completed charging sessions yet — insights will appear after the first session.");
        }
        return insights;
    }

    private String formatHour(String h) {
        try {
            int hour = Integer.parseInt(h.trim());
            String suffix = hour >= 12 ? "PM" : "AM";
            int display = hour % 12 == 0 ? 12 : hour % 12;
            return display + ":00 " + suffix;
        } catch (Exception e) {
            return h;
        }
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
