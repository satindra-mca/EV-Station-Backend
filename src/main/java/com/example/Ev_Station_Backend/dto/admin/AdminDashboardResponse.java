package com.example.Ev_Station_Backend.dto.admin;

public record AdminDashboardResponse(
        long totalAccounts,
        long totalUsers,
        long totalOwners,
        long totalAdmins,
        long totalStations,
        long assignedStations,
        long totalChargers,
        long totalConnectors,
        long totalBookings,
        long todayBookings
) {
}
