package com.taxiflow.web;

import com.taxiflow.dto.DashboardStats;
import com.taxiflow.dto.FareEstimate;
import com.taxiflow.dto.Location;
import com.taxiflow.model.Booking;
import com.taxiflow.model.DriverProfile;
import com.taxiflow.model.User;
import com.taxiflow.service.BookingException;
import com.taxiflow.service.BookingService;
import com.taxiflow.service.LocationService;
import com.taxiflow.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON API used by the home estimator and all three live dashboards. */
@RestController
@RequestMapping("/api")
public class ApiController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd MMM, hh:mm a");

    private final LocationService locationService;
    private final BookingService bookingService;
    private final UserService userService;

    public ApiController(LocationService locationService, BookingService bookingService, UserService userService) {
        this.locationService = locationService;
        this.bookingService = bookingService;
        this.userService = userService;
    }

    @GetMapping("/locations")
    public List<Location> locations() {
        return locationService.findAll();
    }

    @GetMapping("/fare")
    public ResponseEntity<?> fare(@RequestParam String pickup, @RequestParam String drop) {
        try {
            List<FareEstimate> estimates = bookingService.estimate(pickup, drop);
            double km = estimates.get(0).distanceKm();
            return ResponseEntity.ok(Map.of(
                    "pickup", pickup,
                    "drop", drop,
                    "distanceKm", km,
                    "etaMinutes", estimateEtaMinutes(km),
                    "estimates", estimates));
        } catch (BookingException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Current status of a ride, for the passenger or its driver (used for auto-refresh). */
    @GetMapping("/rides/{id}/status")
    public ResponseEntity<?> rideStatus(@PathVariable Long id, Principal principal) {
        User me = userService.getByEmail(principal.getName());
        try {
            Booking b = bookingService.get(id);
            boolean isPassenger = b.getPassenger().getId().equals(me.getId());
            boolean isDriver = b.getDriver() != null && b.getDriver().getId().equals(me.getId());
            if (!isPassenger && !isDriver) {
                return ResponseEntity.status(404).body(Map.of("error", "Booking not found"));
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("id", b.getId());
            body.put("status", b.getStatus().name());
            body.put("label", b.getStatus().getLabel());
            body.put("step", b.getStatus().getStep());
            body.put("cssClass", b.getStatus().getCssClass());
            body.put("active", b.getStatus().isActive());
            body.put("cancellable", b.getStatus().isCancellableByPassenger());
            if (b.getDriver() != null) {
                body.put("driverName", b.getDriver().getFullName());
                body.put("driverPhone", b.getDriver().getPhone());
            }
            return ResponseEntity.ok(body);
        } catch (BookingException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    /** Live JSON snapshot for the Passenger Dashboard. */
    @GetMapping("/passenger/dashboard")
    public Map<String, Object> passengerDashboard(Principal principal) {
        User me = userService.getByEmail(principal.getName());
        Booking active = bookingService.findActiveForPassenger(me).orElse(null);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("completedRides", bookingService.completedCountForPassenger(me));
        stats.put("totalSpent", bookingService.totalSpentForPassenger(me));
        stats.put("totalKm", bookingService.totalDistanceForPassenger(me));
        stats.put("onlineDrivers", bookingService.totalOnlineDrivers());
        stats.put("availableByVehicle", bookingService.onlineDriversByVehicleType());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stats", stats);
        payload.put("activeRide", active != null ? toRideSummary(active, true) : null);
        payload.put("recentRides", bookingService.recentForPassenger(me).stream()
                .map(b -> toRideSummary(b, false)).toList());
        return payload;
    }

    /** Live JSON snapshot for the Driver Dashboard. */
    @GetMapping("/driver/dashboard")
    public Map<String, Object> driverDashboard(Principal principal) {
        User me = userService.getByEmail(principal.getName());
        DriverProfile profile = userService.getDriverProfile(me);
        Booking active = bookingService.findActiveForDriver(me).orElse(null);

        Map<String, Object> profileMap = new LinkedHashMap<>();
        profileMap.put("online", profile.isOnline());
        profileMap.put("verified", profile.isVerified());
        profileMap.put("suspended", profile.isSuspended());
        profileMap.put("canTakeRides", profile.canTakeRides());
        profileMap.put("vehicleType", profile.getVehicleType().name());
        profileMap.put("vehicleLabel", profile.getVehicleType().getLabel());
        profileMap.put("vehicleIcon", profile.getVehicleType().getIcon());
        profileMap.put("vehicleModel", profile.getVehicleModel());
        profileMap.put("vehicleNumber", profile.getVehicleNumber());

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("todayEarnings", bookingService.todayEarningsForDriver(me));
        stats.put("totalEarnings", bookingService.earningsForDriver(me));
        stats.put("completedTrips", bookingService.completedTripsForDriver(me));
        stats.put("totalKm", bookingService.totalDistanceForDriver(me));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("profile", profileMap);
        payload.put("stats", stats);
        payload.put("activeRide", active != null ? toRideSummary(active, false) : null);
        payload.put("requests", bookingService.availableRequestsFor(profile).stream()
                .map(b -> toRideSummary(b, false)).toList());
        payload.put("recentTrips", bookingService.recentForDriver(me).stream()
                .map(b -> toRideSummary(b, false)).toList());
        return payload;
    }

    /** Live JSON snapshot for the Admin Dashboard (KPIs, fleet, active rides, charts). */
    @GetMapping("/admin/dashboard")
    public Map<String, Object> adminDashboard() {
        DashboardStats s = bookingService.stats();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalPassengers", s.totalPassengers());
        stats.put("totalDrivers", s.totalDrivers());
        stats.put("totalBookings", s.totalBookings());
        stats.put("completedRides", s.completedRides());
        stats.put("cancelledRides", s.cancelledRides());
        stats.put("activeRides", s.activeRides());
        stats.put("revenue", s.revenue());
        stats.put("todayRevenue", bookingService.todayRevenue());
        stats.put("onlineDrivers", s.onlineDrivers());
        stats.put("pendingVerification", s.pendingVerification());

        List<Map<String, Object>> onlineDrivers = bookingService.onlineDriverProfiles().stream()
                .map(this::toDriverSummary).toList();
        List<Map<String, Object>> pendingDrivers = bookingService.pendingVerificationProfiles().stream()
                .map(this::toDriverSummary).toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stats", stats);
        payload.put("activeRides", bookingService.activeBookings().stream()
                .map(b -> toRideSummary(b, false)).toList());
        payload.put("onlineDrivers", onlineDrivers);
        payload.put("pendingDrivers", pendingDrivers);
        payload.put("recentBookings", bookingService.recentBookings().stream()
                .map(b -> toRideSummary(b, false)).toList());
        payload.put("analytics", bookingService.adminAnalytics());
        return payload;
    }

    private Map<String, Object> toRideSummary(Booking b, boolean includeDriverProfile) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("pickup", b.getPickupLocation());
        m.put("drop", b.getDropLocation());
        m.put("distanceKm", b.getDistanceKm());
        m.put("etaMinutes", estimateEtaMinutes(b.getDistanceKm()));
        m.put("vehicleType", b.getVehicleType().name());
        m.put("vehicleLabel", b.getVehicleType().getLabel());
        m.put("vehicleIcon", b.getVehicleType().getIcon());
        m.put("fare", b.getFare());
        m.put("paymentMethod", b.getPaymentMethod().name());
        m.put("paymentLabel", b.getPaymentMethod().getLabel());
        m.put("status", b.getStatus().name());
        m.put("statusLabel", b.getStatus().getLabel());
        m.put("statusCss", b.getStatus().getCssClass());
        m.put("step", b.getStatus().getStep());
        m.put("active", b.getStatus().isActive());
        m.put("cancellable", b.getStatus().isCancellableByPassenger());
        m.put("driverActionLabel", b.getStatus().getDriverActionLabel());
        m.put("createdTime", b.getCreatedAt().format(TIME_FMT));
        m.put("createdDateTime", b.getCreatedAt().format(DATE_TIME_FMT));
        m.put("passengerName", b.getPassenger().getFullName());
        m.put("passengerInitials", b.getPassenger().getInitials());
        m.put("passengerPhone", b.getPassenger().getPhone());
        m.put("driverName", b.getDriver() != null ? b.getDriver().getFullName() : null);
        m.put("driverPhone", b.getDriver() != null ? b.getDriver().getPhone() : null);
        m.put("driverInitials", b.getDriver() != null ? b.getDriver().getInitials() : null);
        if (includeDriverProfile && b.getDriver() != null) {
            DriverProfile dp = userService.getDriverProfile(b.getDriver());
            m.put("driverVehicleModel", dp.getVehicleModel());
            m.put("driverVehicleNumber", dp.getVehicleNumber());
        }
        return m;
    }

    private Map<String, Object> toDriverSummary(DriverProfile dp) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", dp.getId());
        m.put("userId", dp.getUser().getId());
        m.put("name", dp.getUser().getFullName());
        m.put("initials", dp.getUser().getInitials());
        m.put("phone", dp.getUser().getPhone());
        m.put("licenceNumber", dp.getLicenceNumber());
        m.put("vehicleType", dp.getVehicleType().name());
        m.put("vehicleLabel", dp.getVehicleType().getLabel());
        m.put("vehicleIcon", dp.getVehicleType().getIcon());
        m.put("vehicleModel", dp.getVehicleModel());
        m.put("vehicleNumber", dp.getVehicleNumber());
        m.put("online", dp.isOnline());
        m.put("verified", dp.isVerified());
        return m;
    }

    private static int estimateEtaMinutes(double distanceKm) {
        return Math.max(4, (int) Math.round(distanceKm * 2.4 + 2));
    }
}
