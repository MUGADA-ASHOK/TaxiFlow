package com.taxiflow.service;

import com.taxiflow.model.VehicleType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fare = (base fare + rate per km x distance) x vehicle multiplier,
 * never less than the vehicle's minimum fare. Rounded to whole rupees.
 */
@Component
public class FareCalculator {

    private final double baseFare;
    private final double ratePerKm;

    public FareCalculator(@Value("${taxiflow.fare.base:30}") double baseFare,
                          @Value("${taxiflow.fare.per-km:12}") double ratePerKm) {
        this.baseFare = baseFare;
        this.ratePerKm = ratePerKm;
    }

    public BigDecimal calculate(double distanceKm, VehicleType vehicleType) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Distance cannot be negative");
        }
        double raw = (baseFare + ratePerKm * distanceKm) * vehicleType.getMultiplier();
        double fare = Math.max(raw, vehicleType.getMinimumFare());
        return BigDecimal.valueOf(fare).setScale(0, RoundingMode.HALF_UP);
    }

    public double getBaseFare() { return baseFare; }
    public double getRatePerKm() { return ratePerKm; }
}
