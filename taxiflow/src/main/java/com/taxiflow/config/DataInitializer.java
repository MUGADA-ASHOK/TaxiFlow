package com.taxiflow.config;

import com.taxiflow.model.*;
import com.taxiflow.repository.BookingRepository;
import com.taxiflow.repository.DriverProfileRepository;
import com.taxiflow.repository.PaymentRepository;
import com.taxiflow.repository.UserRepository;
import com.taxiflow.service.FareCalculator;
import com.taxiflow.service.LocationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Creates the admin account on first start, plus optional demo data
 * (one passenger, three drivers and a few past rides) so the app is easy to show.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final DriverProfileRepository drivers;
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final PasswordEncoder encoder;
    private final LocationService locations;
    private final FareCalculator fares;

    @Value("${taxiflow.admin.email:admin@taxiflow.com}")
    private String adminEmail;

    @Value("${taxiflow.admin.password:admin123}")
    private String adminPassword;

    @Value("${taxiflow.demo-data:true}")
    private boolean demoData;

    public DataInitializer(UserRepository users, DriverProfileRepository drivers,
                           BookingRepository bookings, PaymentRepository payments,
                           PasswordEncoder encoder, LocationService locations, FareCalculator fares) {
        this.users = users;
        this.drivers = drivers;
        this.bookings = bookings;
        this.payments = payments;
        this.encoder = encoder;
        this.locations = locations;
        this.fares = fares;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!users.existsByEmailIgnoreCase(adminEmail)) {
            users.save(new User("TaxiFlow Admin", adminEmail, "9000000000",
                    encoder.encode(adminPassword), Role.ADMIN));
            log.info("Created admin account: {}", adminEmail);
        }
        if (demoData && users.countByRole(Role.PASSENGER) == 0) {
            createDemoData();
            log.info("Demo data loaded (passenger: ravi@taxiflow.com / pass123, driver: suresh@taxiflow.com / driver123)");
        }
    }

    private void createDemoData() {
        User ravi = users.save(new User("Ravi Kumar", "ravi@taxiflow.com", "9876543210",
                encoder.encode("pass123"), Role.PASSENGER));
        User priya = users.save(new User("Priya Sharma", "priya@taxiflow.com", "9876501234",
                encoder.encode("pass123"), Role.PASSENGER));
        User ananya = users.save(new User("Ananya Rao", "ananya@taxiflow.com", "9876598765",
                encoder.encode("pass123"), Role.PASSENGER));
        User karthik = users.save(new User("Karthik Varma", "karthik@taxiflow.com", "9876544321",
                encoder.encode("pass123"), Role.PASSENGER));

        User suresh = users.save(new User("Suresh Babu", "suresh@taxiflow.com", "9848012345",
                encoder.encode("driver123"), Role.DRIVER));
        DriverProfile sureshProfile = new DriverProfile(suresh, "AP3120190012345",
                VehicleType.SEDAN, "AP31 TX 4521", "Maruti Dzire");
        sureshProfile.setVerified(true);
        sureshProfile.setOnline(true);
        drivers.save(sureshProfile);

        User lakshmi = users.save(new User("Lakshmi Devi", "lakshmi@taxiflow.com", "9848098765",
                encoder.encode("driver123"), Role.DRIVER));
        DriverProfile lakshmiProfile = new DriverProfile(lakshmi, "AP3120200067890",
                VehicleType.AUTO, "AP31 AU 7788", "Bajaj RE");
        lakshmiProfile.setVerified(true);
        lakshmiProfile.setOnline(true);
        drivers.save(lakshmiProfile);

        User arjun = users.save(new User("Arjun Naidu", "arjun@taxiflow.com", "9848077889",
                encoder.encode("driver123"), Role.DRIVER));
        DriverProfile arjunProfile = new DriverProfile(arjun, "AP3120180099887",
                VehicleType.SUV, "AP31 SU 9001", "Toyota Innova Crysta");
        arjunProfile.setVerified(true);
        arjunProfile.setOnline(true);
        drivers.save(arjunProfile);

        User meena = users.save(new User("Meena Kumari", "meena@taxiflow.com", "9848033445",
                encoder.encode("driver123"), Role.DRIVER));
        DriverProfile meenaProfile = new DriverProfile(meena, "AP3120210044556",
                VehicleType.HATCHBACK, "AP31 HB 2233", "Maruti Swift");
        meenaProfile.setVerified(true);
        meenaProfile.setOnline(true);
        drivers.save(meenaProfile);

        User kiran = users.save(new User("Kiran Reddy", "kiran@taxiflow.com", "9848055555",
                encoder.encode("driver123"), Role.DRIVER));
        drivers.save(new DriverProfile(kiran, "AP3120210054321",
                VehicleType.HATCHBACK, "AP31 CK 1122", "Hyundai i10"));

        // Multi-day completed trips for realistic charts & history
        pastRide(ravi, suresh, "Visakhapatnam Railway Station", "RK Beach", VehicleType.SEDAN, PaymentMethod.UPI, 6);
        pastRide(karthik, meena, "Dwaraka Bus Station", "Maddilapalem", VehicleType.HATCHBACK, PaymentMethod.CASH, 5);
        pastRide(priya, arjun, "Rushikonda Beach", "Visakhapatnam Airport", VehicleType.SUV, PaymentMethod.CARD, 4);
        pastRide(ananya, lakshmi, "Siripuram", "Jagadamba Junction", VehicleType.AUTO, PaymentMethod.UPI, 4);
        pastRide(ravi, suresh, "MVP Colony", "Visakhapatnam Airport", VehicleType.SEDAN, PaymentMethod.CARD, 3);
        pastRide(karthik, arjun, "Gajuwaka", "Vizag Steel Plant", VehicleType.SUV, PaymentMethod.UPI, 2);
        pastRide(ananya, meena, "Madhurawada", "Kailasagiri", VehicleType.HATCHBACK, PaymentMethod.UPI, 2);
        pastRide(priya, lakshmi, "Jagadamba Junction", "Siripuram", VehicleType.AUTO, PaymentMethod.CASH, 1);
        pastRide(ravi, meena, "Maddilapalem", "Rushikonda Beach", VehicleType.HATCHBACK, PaymentMethod.UPI, 1);
        pastRide(karthik, suresh, "Simhachalam Temple", "Visakhapatnam Railway Station", VehicleType.SEDAN, PaymentMethod.CASH, 0);
        pastRide(ananya, lakshmi, "RK Beach", "Kailasagiri", VehicleType.AUTO, PaymentMethod.UPI, 0);

        // One cancelled ride
        cancelledRide(karthik, "Bheemunipatnam", "Madhurawada", VehicleType.SUV, PaymentMethod.CARD, 2);

        // Live IN_PROGRESS ride for Priya & Arjun (visible on Admin + Priya + Arjun dashboards)
        activeRide(priya, arjun, "RK Beach", "Rushikonda Beach", VehicleType.SUV, PaymentMethod.UPI,
                BookingStatus.IN_PROGRESS);

        // Live open REQUESTED ride for Ananya (visible to Suresh on Driver dashboard)
        openRequest(ananya, "MVP Colony", "Visakhapatnam Airport", VehicleType.SEDAN, PaymentMethod.CARD);
    }

    private void cancelledRide(User passenger, String from, String to,
                               VehicleType type, PaymentMethod method, int daysAgo) {
        double km = locations.distanceKm(from, to);
        LocalDateTime when = LocalDateTime.now().minusDays(daysAgo).minusHours(2);
        Booking b = new Booking();
        b.setPassenger(passenger);
        b.setPickupLocation(from);
        b.setDropLocation(to);
        b.setDistanceKm(km);
        b.setVehicleType(type);
        b.setFare(fares.calculate(km, type));
        b.setPaymentMethod(method);
        b.setStatus(BookingStatus.CANCELLED);
        b.setCreatedAt(when);
        b.setCancelledAt(when.plusMinutes(4));
        b.setCancelledBy("PASSENGER");
        bookings.save(b);
    }

    private void activeRide(User passenger, User driver, String from, String to,
                            VehicleType type, PaymentMethod method, BookingStatus status) {
        double km = locations.distanceKm(from, to);
        LocalDateTime now = LocalDateTime.now();
        Booking b = new Booking();
        b.setPassenger(passenger);
        b.setDriver(driver);
        b.setPickupLocation(from);
        b.setDropLocation(to);
        b.setDistanceKm(km);
        b.setVehicleType(type);
        b.setFare(fares.calculate(km, type));
        b.setPaymentMethod(method);
        b.setStatus(status);
        b.setCreatedAt(now.minusMinutes(12));
        b.setAcceptedAt(now.minusMinutes(10));
        if (status == BookingStatus.IN_PROGRESS) {
            b.setStartedAt(now.minusMinutes(4));
        }
        bookings.save(b);
    }

    private void openRequest(User passenger, String from, String to, VehicleType type, PaymentMethod method) {
        double km = locations.distanceKm(from, to);
        Booking b = new Booking();
        b.setPassenger(passenger);
        b.setPickupLocation(from);
        b.setDropLocation(to);
        b.setDistanceKm(km);
        b.setVehicleType(type);
        b.setFare(fares.calculate(km, type));
        b.setPaymentMethod(method);
        b.setStatus(BookingStatus.REQUESTED);
        b.setCreatedAt(LocalDateTime.now().minusMinutes(2));
        bookings.save(b);
    }

    private void pastRide(User passenger, User driver, String from, String to,
                          VehicleType type, PaymentMethod method, int daysAgo) {
        double km = locations.distanceKm(from, to);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime when = daysAgo == 0
                ? (now.getHour() >= 2 ? now.minusHours(2) : now.toLocalDate().atStartOfDay().plusMinutes(5))
                : now.minusDays(daysAgo);
        Booking b = new Booking();
        b.setPassenger(passenger);
        b.setDriver(driver);
        b.setPickupLocation(from);
        b.setDropLocation(to);
        b.setDistanceKm(km);
        b.setVehicleType(type);
        b.setFare(fares.calculate(km, type));
        b.setPaymentMethod(method);
        b.setStatus(BookingStatus.COMPLETED);
        b.setCreatedAt(when);
        b.setAcceptedAt(when.plusMinutes(2));
        b.setStartedAt(when.plusMinutes(9));
        b.setCompletedAt(when.plusMinutes(30));
        bookings.save(b);

        Payment p = new Payment(b, b.getFare(), method);
        p.setStatus(PaymentStatus.PAID);
        p.setPaidAt(b.getCompletedAt());
        p.setTransactionRef("TXNDEMO" + b.getId());
        payments.save(p);
    }
}
