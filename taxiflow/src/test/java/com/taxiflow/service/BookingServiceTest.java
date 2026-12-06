package com.taxiflow.service;

import com.taxiflow.model.*;
import com.taxiflow.repository.BookingRepository;
import com.taxiflow.repository.DriverProfileRepository;
import com.taxiflow.repository.PaymentRepository;
import com.taxiflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

/** Unit tests for booking rules, with repositories mocked by Mockito. */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookingRepository;
    @Mock DriverProfileRepository driverProfileRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock UserRepository userRepository;

    BookingService service;
    User passenger;
    User driver;
    DriverProfile profile;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, driverProfileRepository, paymentRepository,
                userRepository, new LocationService(), new FareCalculator(30, 12));

        passenger = new User("Ravi", "ravi@test.com", "9876543210", "x", Role.PASSENGER);
        passenger.setId(1L);
        driver = new User("Suresh", "suresh@test.com", "9848012345", "x", Role.DRIVER);
        driver.setId(2L);
        profile = new DriverProfile(driver, "LIC12345", VehicleType.SEDAN, "AP31 TX 1", "Dzire");
        profile.setVerified(true);
        profile.setOnline(true);
    }

    private Booking requestedSedanRide() {
        Booking b = new Booking();
        b.setId(10L);
        b.setPassenger(passenger);
        b.setPickupLocation("RK Beach");
        b.setDropLocation("MVP Colony");
        b.setVehicleType(VehicleType.SEDAN);
        b.setFare(new BigDecimal("120"));
        b.setStatus(BookingStatus.REQUESTED);
        return b;
    }

    @Test
    void createBookingCalculatesDistanceAndFare() {
        when(bookingRepository.findFirstByPassengerAndStatusInOrderByCreatedAtDesc(eq(passenger), anyCollection()))
                .thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking b = service.createBooking(passenger, "Visakhapatnam Railway Station", "RK Beach",
                VehicleType.HATCHBACK, PaymentMethod.UPI);

        assertThat(b.getStatus()).isEqualTo(BookingStatus.REQUESTED);
        assertThat(b.getDistanceKm()).isGreaterThan(0);
        assertThat(b.getFare()).isEqualByComparingTo(new FareCalculator(30, 12)
                .calculate(b.getDistanceKm(), VehicleType.HATCHBACK));
        assertThat(b.getPaymentMethod()).isEqualTo(PaymentMethod.UPI);
    }

    @Test
    void samePickupAndDropIsRejected() {
        assertThatThrownBy(() -> service.createBooking(passenger, "RK Beach", "RK Beach",
                VehicleType.AUTO, PaymentMethod.CASH))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("different");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void passengerCannotHaveTwoActiveRides() {
        when(bookingRepository.findFirstByPassengerAndStatusInOrderByCreatedAtDesc(eq(passenger), anyCollection()))
                .thenReturn(Optional.of(requestedSedanRide()));

        assertThatThrownBy(() -> service.createBooking(passenger, "RK Beach", "MVP Colony",
                VehicleType.SEDAN, PaymentMethod.CASH))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("active ride");
    }

    @Test
    void verifiedOnlineDriverCanAcceptRequest() {
        Booking ride = requestedSedanRide();
        when(driverProfileRepository.findByUser(driver)).thenReturn(Optional.of(profile));
        when(bookingRepository.findFirstByDriverAndStatusInOrderByCreatedAtDesc(eq(driver), anyCollection()))
                .thenReturn(Optional.empty());
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking accepted = service.accept(10L, driver);

        assertThat(accepted.getStatus()).isEqualTo(BookingStatus.DRIVER_ASSIGNED);
        assertThat(accepted.getDriver()).isEqualTo(driver);
        assertThat(accepted.getAcceptedAt()).isNotNull();
    }

    @Test
    void unverifiedDriverCannotAccept() {
        profile.setVerified(false);
        when(driverProfileRepository.findByUser(driver)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> service.accept(10L, driver))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("verified");
    }

    @Test
    void driverCannotAcceptRideForAnotherVehicleType() {
        Booking ride = requestedSedanRide();
        ride.setVehicleType(VehicleType.AUTO);
        when(driverProfileRepository.findByUser(driver)).thenReturn(Optional.of(profile));
        when(bookingRepository.findFirstByDriverAndStatusInOrderByCreatedAtDesc(eq(driver), anyCollection()))
                .thenReturn(Optional.empty());
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> service.accept(10L, driver)).isInstanceOf(BookingException.class);
    }

    @Test
    void completingRideRecordsSimulatedPayment() {
        Booking ride = requestedSedanRide();
        ride.setDriver(driver);
        ride.setStatus(BookingStatus.IN_PROGRESS);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking done = service.advance(10L, driver);

        assertThat(done.getStatus()).isEqualTo(BookingStatus.COMPLETED);
        assertThat(done.getCompletedAt()).isNotNull();
        ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(payment.capture());
        assertThat(payment.getValue().getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getValue().getAmount()).isEqualByComparingTo("120");
    }

    @Test
    void otherDriverCannotUpdateRide() {
        Booking ride = requestedSedanRide();
        ride.setDriver(driver);
        ride.setStatus(BookingStatus.DRIVER_ASSIGNED);
        User other = new User("Other", "o@test.com", "9000000001", "x", Role.DRIVER);
        other.setId(99L);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> service.advance(10L, other))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("not assigned");
    }

    @Test
    void passengerCannotCancelAfterTripStarts() {
        Booking ride = requestedSedanRide();
        ride.setStatus(BookingStatus.IN_PROGRESS);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> service.cancelByPassenger(10L, passenger))
                .isInstanceOf(BookingException.class);
    }

    @Test
    void rejectedRequestIsHiddenFromThatDriver() {
        Booking ride = requestedSedanRide();
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(ride));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        service.reject(10L, driver);

        when(bookingRepository.findFirstByDriverAndStatusInOrderByCreatedAtDesc(eq(driver), anyCollection()))
                .thenReturn(Optional.empty());
        when(bookingRepository.findByStatusAndVehicleTypeOrderByCreatedAtAsc(BookingStatus.REQUESTED, VehicleType.SEDAN))
                .thenReturn(java.util.List.of(ride));

        assertThat(service.availableRequestsFor(profile)).isEmpty();
    }
}
