package com.taxiflow.repository;

import com.taxiflow.model.Booking;
import com.taxiflow.model.BookingStatus;
import com.taxiflow.model.User;
import com.taxiflow.model.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByPassengerOrderByCreatedAtDesc(User passenger);

    List<Booking> findTop5ByPassengerOrderByCreatedAtDesc(User passenger);

    List<Booking> findTop5ByDriverOrderByCreatedAtDesc(User driver);

    List<Booking> findByDriverOrderByCreatedAtDesc(User driver);

    Optional<Booking> findFirstByPassengerAndStatusInOrderByCreatedAtDesc(User passenger,
                                                                         Collection<BookingStatus> statuses);

    Optional<Booking> findFirstByDriverAndStatusInOrderByCreatedAtDesc(User driver,
                                                                      Collection<BookingStatus> statuses);

    List<Booking> findByStatusAndVehicleTypeOrderByCreatedAtAsc(BookingStatus status, VehicleType vehicleType);

    List<Booking> findAllByOrderByCreatedAtDesc();

    List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);

    List<Booking> findByStatusInOrderByCreatedAtDesc(Collection<BookingStatus> statuses);

    List<Booking> findTop6ByOrderByCreatedAtDesc();

    List<Booking> findTop10ByOrderByCreatedAtDesc();

    List<Booking> findByCreatedAtAfterOrderByCreatedAtAsc(LocalDateTime since);

    long countByStatus(BookingStatus status);

    long countByStatusIn(Collection<BookingStatus> statuses);

    long countByPassengerAndStatus(User passenger, BookingStatus status);

    long countByDriverAndStatus(User driver, BookingStatus status);

    @Query("select sum(b.fare) from Booking b where b.status = :status")
    BigDecimal sumFareByStatus(@Param("status") BookingStatus status);

    @Query("select sum(b.fare) from Booking b where b.status = :status and b.completedAt >= :since")
    BigDecimal sumFareByStatusAndCompletedAtAfter(@Param("status") BookingStatus status,
                                                  @Param("since") LocalDateTime since);

    @Query("select sum(b.fare) from Booking b where b.passenger = :passenger and b.status = :status")
    BigDecimal sumFareByPassengerAndStatus(@Param("passenger") User passenger, @Param("status") BookingStatus status);

    @Query("select sum(b.distanceKm) from Booking b where b.passenger = :passenger and b.status = :status")
    Double sumDistanceByPassengerAndStatus(@Param("passenger") User passenger, @Param("status") BookingStatus status);

    @Query("select sum(b.fare) from Booking b where b.driver = :driver and b.status = :status")
    BigDecimal sumFareByDriverAndStatus(@Param("driver") User driver, @Param("status") BookingStatus status);

    @Query("select sum(b.fare) from Booking b where b.driver = :driver and b.status = :status and b.completedAt >= :since")
    BigDecimal sumFareByDriverAndStatusAndCompletedAtAfter(@Param("driver") User driver,
                                                           @Param("status") BookingStatus status,
                                                           @Param("since") LocalDateTime since);

    @Query("select sum(b.distanceKm) from Booking b where b.driver = :driver and b.status = :status")
    Double sumDistanceByDriverAndStatus(@Param("driver") User driver, @Param("status") BookingStatus status);
}
