package com.taxiflow.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DistanceCalculatorTest {

    @Test
    void samePointIsZeroKm() {
        assertThat(DistanceCalculator.haversineKm(17.72, 83.29, 17.72, 83.29)).isEqualTo(0.0);
    }

    @Test
    void oneDegreeOfLatitudeIsAbout111Km() {
        assertThat(DistanceCalculator.haversineKm(17.0, 83.0, 18.0, 83.0)).isCloseTo(111.2, within(0.5));
    }

    @Test
    void distanceIsSymmetric() {
        double ab = DistanceCalculator.haversineKm(17.7215, 83.2895, 17.7142, 83.3237);
        double ba = DistanceCalculator.haversineKm(17.7142, 83.3237, 17.7215, 83.2895);
        assertThat(ab).isCloseTo(ba, within(1e-9));
    }

    @Test
    void roundsToOneDecimal() {
        assertThat(DistanceCalculator.round1(7.46)).isEqualTo(7.5);
        assertThat(DistanceCalculator.round1(7.44)).isEqualTo(7.4);
    }

    @Test
    void locationServiceUsesPresetPlaces() {
        LocationService locations = new LocationService();
        double km = locations.distanceKm("Visakhapatnam Railway Station", "RK Beach");
        assertThat(km).isBetween(3.0, 4.5);
        assertThat(locations.findAll()).isNotEmpty();
    }
}
