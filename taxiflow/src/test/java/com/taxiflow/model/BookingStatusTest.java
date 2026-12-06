package com.taxiflow.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BookingStatusTest {

    @Test
    void driverMovesRideThroughTheFlowInOrder() {
        assertThat(BookingStatus.DRIVER_ASSIGNED.nextDriverStatus()).isEqualTo(BookingStatus.DRIVER_ARRIVING);
        assertThat(BookingStatus.DRIVER_ARRIVING.nextDriverStatus()).isEqualTo(BookingStatus.IN_PROGRESS);
        assertThat(BookingStatus.IN_PROGRESS.nextDriverStatus()).isEqualTo(BookingStatus.COMPLETED);
        assertThat(BookingStatus.COMPLETED.nextDriverStatus()).isNull();
        assertThat(BookingStatus.CANCELLED.nextDriverStatus()).isNull();
    }

    @Test
    void stepsCannotBeSkipped() {
        assertThat(BookingStatus.DRIVER_ASSIGNED.canMoveTo(BookingStatus.COMPLETED)).isFalse();
        assertThat(BookingStatus.REQUESTED.canMoveTo(BookingStatus.IN_PROGRESS)).isFalse();
    }

    @Test
    void passengerCanOnlyCancelBeforeTripStarts() {
        assertThat(BookingStatus.REQUESTED.isCancellableByPassenger()).isTrue();
        assertThat(BookingStatus.DRIVER_ARRIVING.isCancellableByPassenger()).isTrue();
        assertThat(BookingStatus.IN_PROGRESS.isCancellableByPassenger()).isFalse();
        assertThat(BookingStatus.COMPLETED.isCancellableByPassenger()).isFalse();
    }
}
