package com.taxiflow.web;

import com.taxiflow.dto.DashboardStats;
import com.taxiflow.model.*;
import com.taxiflow.repository.DriverProfileRepository;
import com.taxiflow.repository.UserRepository;
import com.taxiflow.service.BookingService;
import com.taxiflow.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integration tests: full Spring context with an in-memory H2 database. */
@SpringBootTest(properties = "taxiflow.demo-data=false")
@AutoConfigureMockMvc
class TaxiFlowApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired BookingService bookingService;
    @Autowired UserService userService;
    @Autowired UserRepository userRepository;
    @Autowired DriverProfileRepository driverProfileRepository;
    @Autowired PasswordEncoder encoder;

    @Test
    void homePageLoads() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("TaxiFlow")));
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void fareApiReturnsAnEstimateForEveryVehicle() throws Exception {
        mvc.perform(get("/api/fare").param("pickup", "RK Beach").param("drop", "MVP Colony"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimates.length()").value(VehicleType.values().length));
    }

    @Test
    void adminPagesNeedLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void passengerCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/admin").with(user("p@test.com").roles("PASSENGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminLoginGoesToAdminDashboard() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("admin@taxiflow.com").password("admin123"))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("admin@taxiflow.com").password("nope"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void adminDashboardRenders() throws Exception {
        mvc.perform(get("/admin").with(user("admin@taxiflow.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Admin dashboard")));
    }

    /** Expected outcome from the problem statement: book -> accept -> complete -> visible to admin. */
    @Test
    void fullRideFlowFromBookingToCompletion() throws Exception {
        User passenger = userRepository.save(new User("Flow Passenger", "flow.p@test.com", "9876500000",
                encoder.encode("secret1"), Role.PASSENGER));
        User driver = userRepository.save(new User("Flow Driver", "flow.d@test.com", "9876500001",
                encoder.encode("secret1"), Role.DRIVER));
        DriverProfile profile = new DriverProfile(driver, "LICFLOW001", VehicleType.SUV, "AP31 ZZ 1", "Innova");
        profile.setVerified(true);
        driverProfileRepository.save(profile);
        userService.setOnline(driver, true);

        DashboardStats before = bookingService.stats();

        Booking booking = bookingService.createBooking(passenger, "Visakhapatnam Airport", "Rushikonda Beach",
                VehicleType.SUV, PaymentMethod.UPI);
        assertThat(bookingService.availableRequestsFor(userService.getDriverProfile(driver)))
                .extracting(Booking::getId).contains(booking.getId());

        bookingService.accept(booking.getId(), driver);
        bookingService.advance(booking.getId(), driver); // arrived
        bookingService.advance(booking.getId(), driver); // trip started
        Booking done = bookingService.advance(booking.getId(), driver); // completed

        assertThat(done.getStatus()).isEqualTo(BookingStatus.COMPLETED);
        assertThat(bookingService.paymentFor(done)).isPresent();
        assertThat(bookingService.historyForPassenger(passenger)).extracting(Booking::getId).contains(done.getId());
        assertThat(bookingService.earningsForDriver(driver)).isEqualByComparingTo(done.getFare());

        DashboardStats after = bookingService.stats();
        assertThat(after.completedRides()).isEqualTo(before.completedRides() + 1);
        assertThat(after.revenue()).isEqualByComparingTo(before.revenue().add(done.getFare()));

        mvc.perform(get("/passenger/rides/" + done.getId()).with(user("flow.p@test.com").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Payment received")));
    }

    @Test
    void passengerDashboardAndDriverDashboardRender() throws Exception {
        userRepository.save(new User("Page Passenger", "page.p@test.com", "9876511111",
                encoder.encode("secret1"), Role.PASSENGER));
        User d = userRepository.save(new User("Page Driver", "page.d@test.com", "9876522222",
                encoder.encode("secret1"), Role.DRIVER));
        driverProfileRepository.save(new DriverProfile(d, "LICPAGE01", VehicleType.AUTO, "AP31 A 1", "Bajaj"));

        mvc.perform(get("/passenger").with(user("page.p@test.com").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Book a ride")));
        mvc.perform(get("/driver").with(user("page.d@test.com").roles("DRIVER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("waiting for admin verification")));
    }

    @Test
    void liveDashboardApisEnforceRolesAndReturnDynamicPayload() throws Exception {
        userRepository.save(new User("Api Passenger", "api.p@test.com", "9876533333",
                encoder.encode("secret1"), Role.PASSENGER));
        User d = userRepository.save(new User("Api Driver", "api.d@test.com", "9876544444",
                encoder.encode("secret1"), Role.DRIVER));
        DriverProfile dp = new DriverProfile(d, "LICAPI01", VehicleType.SEDAN, "AP31 S 99", "City");
        dp.setVerified(true);
        dp.setOnline(true);
        driverProfileRepository.save(dp);

        mvc.perform(get("/api/passenger/dashboard").with(user("api.p@test.com").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.onlineDrivers").isNumber())
                .andExpect(jsonPath("$.stats.availableByVehicle.SEDAN").isNumber());

        mvc.perform(get("/api/driver/dashboard").with(user("api.d@test.com").roles("DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.online").value(true))
                .andExpect(jsonPath("$.stats.completedTrips").isNumber());

        mvc.perform(get("/api/admin/dashboard").with(user("admin@taxiflow.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analytics.dailyTrend.length()").value(7))
                .andExpect(jsonPath("$.analytics.byVehicle.length()").value(VehicleType.values().length));

        // Role isolation check
        mvc.perform(get("/api/admin/dashboard").with(user("api.p@test.com").roles("PASSENGER")))
                .andExpect(status().isForbidden());
    }
}
