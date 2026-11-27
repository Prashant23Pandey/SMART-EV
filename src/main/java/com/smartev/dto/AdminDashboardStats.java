package com.smartev.dto;

/** Aggregated numbers for the ADMIN dashboard cards. */
public class AdminDashboardStats {

    private int totalUsers;
    private int totalStations;
    private int totalChargers;
    private int availableChargers;
    private int occupiedChargers;
    private int activeSessions;
    private int todaysBookings;
    private double todaysEnergy;    // kWh
    private double todaysRevenue;   // Rs.
    private double totalRevenue;    // Rs.

    public int getTotalUsers() { return totalUsers; }
    public void setTotalUsers(int totalUsers) { this.totalUsers = totalUsers; }

    public int getTotalStations() { return totalStations; }
    public void setTotalStations(int totalStations) { this.totalStations = totalStations; }

    public int getTotalChargers() { return totalChargers; }
    public void setTotalChargers(int totalChargers) { this.totalChargers = totalChargers; }

    public int getAvailableChargers() { return availableChargers; }
    public void setAvailableChargers(int availableChargers) { this.availableChargers = availableChargers; }

    public int getOccupiedChargers() { return occupiedChargers; }
    public void setOccupiedChargers(int occupiedChargers) { this.occupiedChargers = occupiedChargers; }

    public int getActiveSessions() { return activeSessions; }
    public void setActiveSessions(int activeSessions) { this.activeSessions = activeSessions; }

    public int getTodaysBookings() { return todaysBookings; }
    public void setTodaysBookings(int todaysBookings) { this.todaysBookings = todaysBookings; }

    public double getTodaysEnergy() { return todaysEnergy; }
    public void setTodaysEnergy(double todaysEnergy) { this.todaysEnergy = todaysEnergy; }

    public double getTodaysRevenue() { return todaysRevenue; }
    public void setTodaysRevenue(double todaysRevenue) { this.todaysRevenue = todaysRevenue; }

    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }
}
