package com.taxiflow.service;

import com.taxiflow.model.VehicleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FareCalculatorTest {

    private final FareCalculator calculator = new FareCalculator(30, 12);

    @Test
    void hatchbackFareIsBasePlusRateTimesDistance() {
        // (30 + 12 x 10) x 1.0 = 150
        assertThat(calculator.calculate(10, VehicleType.HATCHBACK)).isEqualByComparingTo("150");
    }

    @Test
    void vehicleMultiplierIsApplied() {
        // (30 + 12 x 10) x 1.25 = 187.5 -> 188
        assertThat(calculator.calculate(10, VehicleType.SEDAN)).isEqualByComparingTo("188");
        // (30 + 12 x 10) x 1.6 = 240
        assertThat(calculator.calculate(10, VehicleType.SUV)).isEqualByComparingTo("240");
    }

    @Test
    void minimumFareAppliesToShortTrips() {
        assertThat(calculator.calculate(0.5, VehicleType.AUTO)).isEqualByComparingTo("40");
        assertThat(calculator.calculate(0.5, VehicleType.SUV)).isEqualByComparingTo("120");
    }

    @Test
    void biggerVehiclesCostMoreForTheSameTrip() {
        BigDecimal auto = calculator.calculate(8, VehicleType.AUTO);
        BigDecimal hatch = calculator.calculate(8, VehicleType.HATCHBACK);
        BigDecimal sedan = calculator.calculate(8, VehicleType.SEDAN);
        BigDecimal suv = calculator.calculate(8, VehicleType.SUV);
        assertThat(auto).isLessThan(hatch);
        assertThat(hatch).isLessThan(sedan);
        assertThat(sedan).isLessThan(suv);
    }

    @Test
    void negativeDistanceIsRejected() {
        assertThatThrownBy(() -> calculator.calculate(-1, VehicleType.AUTO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
