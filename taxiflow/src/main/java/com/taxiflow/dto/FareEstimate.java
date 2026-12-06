package com.taxiflow.dto;

import com.taxiflow.model.VehicleType;

import java.math.BigDecimal;

public record FareEstimate(VehicleType vehicleType, String label, String icon, int seats,
                           double distanceKm, BigDecimal fare) {

    public static FareEstimate of(VehicleType type, double distanceKm, BigDecimal fare) {
        return new FareEstimate(type, type.getLabel(), type.getIcon(), type.getSeats(), distanceKm, fare);
    }
}
