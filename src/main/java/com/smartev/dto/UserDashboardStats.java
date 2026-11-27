package com.smartev.dto;

/** Aggregated numbers for the USER dashboard cards. */
public class UserDashboardStats {

    private int totalBookings;
    private int upcomingBookings;
    private int activeSessions;
    private double totalEnergyConsumed;   // kWh
    private double totalAmountSpent;      // Rs.

    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }

    public int getUpcomingBookings() { return upcomingBookings; }
    public void setUpcomingBookings(int upcomingBookings) { this.upcomingBookings = upcomingBookings; }

    public int getActiveSessions() { return activeSessions; }
    public void setActiveSessions(int activeSessions) { this.activeSessions = activeSessions; }

    public double getTotalEnergyConsumed() { return totalEnergyConsumed; }
    public void setTotalEnergyConsumed(double totalEnergyConsumed) { this.totalEnergyConsumed = totalEnergyConsumed; }

    public double getTotalAmountSpent() { return totalAmountSpent; }
    public void setTotalAmountSpent(double totalAmountSpent) { this.totalAmountSpent = totalAmountSpent; }
}
