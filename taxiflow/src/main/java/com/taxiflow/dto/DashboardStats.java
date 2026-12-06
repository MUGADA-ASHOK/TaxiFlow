package com.taxiflow.dto;

import java.math.BigDecimal;

public record DashboardStats(long totalPassengers,
                             long totalDrivers,
                             long totalBookings,
                             long completedRides,
                             long cancelledRides,
                             long activeRides,
                             BigDecimal revenue,
                             long onlineDrivers,
                             long pendingVerification) {
}
