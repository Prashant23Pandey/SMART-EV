package com.smartev.dto;

/**
 * Simple energy summary used on the admin Energy Monitoring page.
 * Also reused as a generic label/value pair for charts.
 */
public class EnergySummary {

    private String label;
    private double energyKwh;
    private double revenue;
    private int sessionCount;

    public EnergySummary() {
    }

    public EnergySummary(String label, double energyKwh, double revenue, int sessionCount) {
        this.label = label;
        this.energyKwh = energyKwh;
        this.revenue = revenue;
        this.sessionCount = sessionCount;
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public double getEnergyKwh() { return energyKwh; }
    public void setEnergyKwh(double energyKwh) { this.energyKwh = energyKwh; }

    public double getRevenue() { return revenue; }
    public void setRevenue(double revenue) { this.revenue = revenue; }

    public int getSessionCount() { return sessionCount; }
    public void setSessionCount(int sessionCount) { this.sessionCount = sessionCount; }
}
