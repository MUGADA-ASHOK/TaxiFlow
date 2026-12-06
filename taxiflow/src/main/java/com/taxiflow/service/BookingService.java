package com.taxiflow.service;

import com.taxiflow.dto.DashboardStats;
import com.taxiflow.dto.FareEstimate;
import com.taxiflow.model.*;
import com.taxiflow.repository.BookingRepository;
import com.taxiflow.repository.DriverProfileRepository;
import com.taxiflow.repository.PaymentRepository;
import com.taxiflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final LocationService locationService;
    private final FareCalculator fareCalculator;

    public BookingService(BookingRepository bookingRepository,
                          DriverProfileRepository driverProfileRepository,
                          PaymentRepository paymentRepository,
                          UserRepository userRepository,
                          LocationService locationService,
                          FareCalculator fareCalculator) {
        this.bookingRepository = bookingRepository;
        this.driverProfileRepository = driverProfileRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.locationService = locationService;
        this.fareCalculator = fareCalculator;
    }

    // ---------------------------------------------------------------- fare

    /** Distance and estimated fare for every vehicle type. */
    public List<FareEstimate> estimate(String pickup, String drop) {
        double km = validatedDistance(pickup, drop);
        return Arrays.stream(VehicleType.values())
                .map(t -> FareEstimate.of(t, km, fareCalculator.calculate(km, t)))
                .toList();
    }

    private double validatedDistance(String pickup, String drop) {
        if (pickup == null || pickup.isBlank() || drop == null || drop.isBlank()) {
            throw new BookingException("Please choose both pickup and drop locations");
        }
        if (pickup.trim().equalsIgnoreCase(drop.trim())) {
            throw new BookingException("Pickup and drop locations must be different");
        }
        return locationService.distanceKm(pickup, drop);
    }

    // ----------------------------------------------------------- passenger

    @Transactional
    public Booking createBooking(User passenger, String pickup, String drop,
                                 VehicleType vehicleType, PaymentMethod paymentMethod) {
        if (vehicleType == null) {
            throw new BookingException("Please choose a vehicle type");
        }
        double km = validatedDistance(pickup, drop);
        if (findActiveForPassenger(passenger).isPresent()) {
            throw new BookingException("You already have an active ride. Finish or cancel it first");
        }
        Booking booking = new Booking();
        booking.setPassenger(passenger);
        booking.setPickupLocation(locationService.require(pickup).name());
        booking.setDropLocation(locationService.require(drop).name());
        booking.setDistanceKm(km);
        booking.setVehicleType(vehicleType);
        booking.setFare(fareCalculator.calculate(km, vehicleType));
        booking.setPaymentMethod(paymentMethod == null ? PaymentMethod.CASH : paymentMethod);
        booking.setStatus(BookingStatus.REQUESTED);
        return bookingRepository.save(booking);
    }

    public Optional<Booking> findActiveForPassenger(User passenger) {
        return bookingRepository.findFirstByPassengerAndStatusInOrderByCreatedAtDesc(
                passenger, BookingStatus.ACTIVE);
    }

    public List<Booking> historyForPassenger(User passenger) {
        return bookingRepository.findByPassengerOrderByCreatedAtDesc(passenger);
    }

    public List<Booking> recentForPassenger(User passenger) {
        return bookingRepository.findTop5ByPassengerOrderByCreatedAtDesc(passenger);
    }

    public long completedCountForPassenger(User passenger) {
        return bookingRepository.countByPassengerAndStatus(passenger, BookingStatus.COMPLETED);
    }

    public BigDecimal totalSpentForPassenger(User passenger) {
        return orZero(bookingRepository.sumFareByPassengerAndStatus(passenger, BookingStatus.COMPLETED));
    }

    public double totalDistanceForPassenger(User passenger) {
        Double d = bookingRepository.sumDistanceByPassengerAndStatus(passenger, BookingStatus.COMPLETED);
        return d == null ? 0.0 : DistanceCalculator.round1(d);
    }

    public Map<String, Long> onlineDriversByVehicleType() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (VehicleType vt : VehicleType.values()) {
            map.put(vt.name(), driverProfileRepository.countByVehicleTypeAndOnlineTrue(vt));
        }
        return map;
    }

    public long totalOnlineDrivers() {
        return driverProfileRepository.countByOnlineTrue();
    }

    /** Booking that belongs to this passenger (prevents viewing other people's rides). */
    public Booking getForPassenger(Long id, User passenger) {
        Booking booking = get(id);
        if (!booking.getPassenger().getId().equals(passenger.getId())) {
            throw new BookingException("Booking not found");
        }
        return booking;
    }

    @Transactional
    public Booking cancelByPassenger(Long id, User passenger) {
        Booking booking = getForPassenger(id, passenger);
        if (!booking.getStatus().isCancellableByPassenger()) {
            throw new BookingException("This ride can no longer be cancelled");
        }
        return cancel(booking, "PASSENGER");
    }

    // -------------------------------------------------------------- driver

    /** Open requests this driver may accept: same vehicle type, not rejected by them. */
    public List<Booking> availableRequestsFor(DriverProfile profile) {
        if (!profile.isOnline() || !profile.canTakeRides() || findActiveForDriver(profile.getUser()).isPresent()) {
            return List.of();
        }
        Long driverId = profile.getUser().getId();
        return bookingRepository
                .findByStatusAndVehicleTypeOrderByCreatedAtAsc(BookingStatus.REQUESTED, profile.getVehicleType())
                .stream()
                .filter(b -> !b.getRejectedByDriverIds().contains(driverId))
                .toList();
    }

    public Optional<Booking> findActiveForDriver(User driver) {
        return bookingRepository.findFirstByDriverAndStatusInOrderByCreatedAtDesc(
                driver, BookingStatus.DRIVER_ACTIVE);
    }

    @Transactional
    public Booking accept(Long bookingId, User driver) {
        DriverProfile profile = driverProfileRepository.findByUser(driver)
                .orElseThrow(() -> new BookingException("Driver profile not found"));
        if (!profile.canTakeRides()) {
            throw new BookingException("Your account must be verified and active to accept rides");
        }
        if (!profile.isOnline()) {
            throw new BookingException("Go online to accept rides");
        }
        if (findActiveForDriver(driver).isPresent()) {
            throw new BookingException("Finish your current ride before accepting another");
        }
        Booking booking = get(bookingId);
        if (booking.getStatus() != BookingStatus.REQUESTED) {
            throw new BookingException("Sorry, this ride is no longer available");
        }
        if (booking.getVehicleType() != profile.getVehicleType()) {
            throw new BookingException("This ride needs a " + booking.getVehicleType().getLabel());
        }
        booking.setDriver(driver);
        booking.setStatus(BookingStatus.DRIVER_ASSIGNED);
        booking.setAcceptedAt(LocalDateTime.now());
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking reject(Long bookingId, User driver) {
        Booking booking = get(bookingId);
        if (booking.getStatus() != BookingStatus.REQUESTED) {
            throw new BookingException("This ride is no longer open");
        }
        booking.getRejectedByDriverIds().add(driver.getId());
        return bookingRepository.save(booking);
    }

    /** Moves the driver's ride one step forward: Arrived -> Trip started -> Completed. */
    @Transactional
    public Booking advance(Long bookingId, User driver) {
        Booking booking = get(bookingId);
        if (booking.getDriver() == null || !booking.getDriver().getId().equals(driver.getId())) {
            throw new BookingException("This ride is not assigned to you");
        }
        BookingStatus next = booking.getStatus().nextDriverStatus();
        if (!booking.getStatus().canMoveTo(next)) {
            throw new BookingException("This ride cannot be updated any further");
        }
        booking.setStatus(next);
        if (next == BookingStatus.IN_PROGRESS) {
            booking.setStartedAt(LocalDateTime.now());
        }
        if (next == BookingStatus.COMPLETED) {
            booking.setCompletedAt(LocalDateTime.now());
            recordPayment(booking);
        }
        return bookingRepository.save(booking);
    }

    /** Simulated payment: marks the fare as paid with a fake transaction reference. */
    private void recordPayment(Booking booking) {
        Payment payment = new Payment(booking, booking.getFare(), booking.getPaymentMethod());
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        payment.setTransactionRef("TXN" + System.currentTimeMillis() % 100000000
                + ThreadLocalRandom.current().nextInt(100, 999));
        paymentRepository.save(payment);
    }

    public List<Booking> historyForDriver(User driver) {
        return bookingRepository.findByDriverOrderByCreatedAtDesc(driver);
    }

    public List<Booking> recentForDriver(User driver) {
        return bookingRepository.findTop5ByDriverOrderByCreatedAtDesc(driver);
    }

    public BigDecimal earningsForDriver(User driver) {
        return orZero(bookingRepository.sumFareByDriverAndStatus(driver, BookingStatus.COMPLETED));
    }

    public BigDecimal todayEarningsForDriver(User driver) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        return orZero(bookingRepository.sumFareByDriverAndStatusAndCompletedAtAfter(
                driver, BookingStatus.COMPLETED, startOfDay));
    }

    public double totalDistanceForDriver(User driver) {
        Double d = bookingRepository.sumDistanceByDriverAndStatus(driver, BookingStatus.COMPLETED);
        return d == null ? 0.0 : DistanceCalculator.round1(d);
    }

    public long completedTripsForDriver(User driver) {
        return bookingRepository.countByDriverAndStatus(driver, BookingStatus.COMPLETED);
    }

    /** Booking visible to this driver: their own ride, or an open request. */
    public Booking getForDriver(Long id, User driver) {
        Booking booking = get(id);
        boolean mine = booking.getDriver() != null && booking.getDriver().getId().equals(driver.getId());
        if (!mine && booking.getStatus() != BookingStatus.REQUESTED) {
            throw new BookingException("Booking not found");
        }
        return booking;
    }

    // --------------------------------------------------------------- admin

    @Transactional
    public Booking cancelByAdmin(Long id) {
        Booking booking = get(id);
        if (!booking.getStatus().isActive()) {
            throw new BookingException("Only active bookings can be cancelled");
        }
        return cancel(booking, "ADMIN");
    }

    public List<Booking> allBookings(BookingStatus filter) {
        return filter == null
                ? bookingRepository.findAllByOrderByCreatedAtDesc()
                : bookingRepository.findByStatusOrderByCreatedAtDesc(filter);
    }

    public List<Booking> recentBookings() {
        return bookingRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public List<Booking> activeBookings() {
        return bookingRepository.findByStatusInOrderByCreatedAtDesc(BookingStatus.ACTIVE);
    }

    public List<DriverProfile> onlineDriverProfiles() {
        return driverProfileRepository.findByOnlineTrueOrderByIdAsc();
    }

    public List<DriverProfile> pendingVerificationProfiles() {
        return driverProfileRepository.findByVerifiedFalseAndSuspendedFalseOrderByIdDesc();
    }

    public BigDecimal todayRevenue() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        return orZero(bookingRepository.sumFareByStatusAndCompletedAtAfter(BookingStatus.COMPLETED, startOfDay));
    }

    /** Aggregated real-time analytics for the admin dashboard charts. */
    public Map<String, Object> adminAnalytics() {
        List<Booking> all = bookingRepository.findAllByOrderByCreatedAtDesc();

        Map<VehicleType, long[]> vehicleCounts = new EnumMap<>(VehicleType.class);
        Map<VehicleType, BigDecimal> vehicleRev = new EnumMap<>(VehicleType.class);
        for (VehicleType vt : VehicleType.values()) {
            vehicleCounts.put(vt, new long[]{0});
            vehicleRev.put(vt, BigDecimal.ZERO);
        }

        Map<BookingStatus, Long> statusCounts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus st : BookingStatus.values()) {
            statusCounts.put(st, 0L);
        }

        Map<PaymentMethod, Long> paymentCounts = new EnumMap<>(PaymentMethod.class);
        Map<PaymentMethod, BigDecimal> paymentRev = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod pm : PaymentMethod.values()) {
            paymentCounts.put(pm, 0L);
            paymentRev.put(pm, BigDecimal.ZERO);
        }

        LocalDate today = LocalDate.now();
        Map<LocalDate, Long> dailyBookings = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> dailyRevenue = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dailyBookings.put(d, 0L);
            dailyRevenue.put(d, BigDecimal.ZERO);
        }

        for (Booking b : all) {
            statusCounts.merge(b.getStatus(), 1L, Long::sum);
            if (b.getStatus() == BookingStatus.COMPLETED) {
                vehicleCounts.get(b.getVehicleType())[0]++;
                vehicleRev.merge(b.getVehicleType(), b.getFare(), BigDecimal::add);
                paymentCounts.merge(b.getPaymentMethod(), 1L, Long::sum);
                paymentRev.merge(b.getPaymentMethod(), b.getFare(), BigDecimal::add);
            }
            LocalDate createdDay = b.getCreatedAt().toLocalDate();
            if (dailyBookings.containsKey(createdDay)) {
                dailyBookings.merge(createdDay, 1L, Long::sum);
                if (b.getStatus() == BookingStatus.COMPLETED) {
                    dailyRevenue.merge(createdDay, b.getFare(), BigDecimal::add);
                }
            }
        }

        List<Map<String, Object>> byVehicle = Arrays.stream(VehicleType.values()).map(vt -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", vt.name());
            m.put("label", vt.getLabel());
            m.put("icon", vt.getIcon());
            m.put("trips", vehicleCounts.get(vt)[0]);
            m.put("revenue", vehicleRev.get(vt));
            return m;
        }).toList();

        List<Map<String, Object>> byStatus = Arrays.stream(BookingStatus.values()).map(st -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", st.name());
            m.put("label", st.getLabel());
            m.put("cssClass", st.getCssClass());
            m.put("count", statusCounts.get(st));
            return m;
        }).toList();

        List<Map<String, Object>> byPayment = Arrays.stream(PaymentMethod.values()).map(pm -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("method", pm.name());
            m.put("label", pm.getLabel());
            m.put("count", paymentCounts.get(pm));
            m.put("revenue", paymentRev.get(pm));
            return m;
        }).toList();

        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("dd MMM");
        List<Map<String, Object>> dailyTrend = dailyBookings.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", e.getKey().format(dayFmt));
            m.put("bookings", e.getValue());
            m.put("revenue", dailyRevenue.get(e.getKey()));
            return m;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("byVehicle", byVehicle);
        result.put("byStatus", byStatus);
        result.put("byPayment", byPayment);
        result.put("dailyTrend", dailyTrend);
        return result;
    }

    public DashboardStats stats() {
        return new DashboardStats(
                userRepository.countByRole(Role.PASSENGER),
                userRepository.countByRole(Role.DRIVER),
                bookingRepository.count(),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                bookingRepository.countByStatus(BookingStatus.CANCELLED),
                bookingRepository.countByStatusIn(BookingStatus.ACTIVE),
                orZero(bookingRepository.sumFareByStatus(BookingStatus.COMPLETED)),
                driverProfileRepository.countByOnlineTrue(),
                driverProfileRepository.countByVerifiedFalse());
    }

    public Optional<Payment> paymentFor(Booking booking) {
        return paymentRepository.findByBooking(booking);
    }

    // ------------------------------------------------------------- helpers

    public Booking get(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new BookingException("Booking not found"));
    }

    private Booking cancel(Booking booking, String by) {
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancelledBy(by);
        return bookingRepository.save(booking);
    }

    private static BigDecimal orZero(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }
}
