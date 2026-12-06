package com.taxiflow.web;

import com.taxiflow.dto.BookingForm;
import com.taxiflow.model.Booking;
import com.taxiflow.model.BookingStatus;
import com.taxiflow.model.PaymentMethod;
import com.taxiflow.model.User;
import com.taxiflow.model.VehicleType;
import com.taxiflow.service.BookingException;
import com.taxiflow.service.BookingService;
import com.taxiflow.service.LocationService;
import com.taxiflow.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/passenger")
public class PassengerController {

    private final BookingService bookingService;
    private final UserService userService;
    private final LocationService locationService;

    public PassengerController(BookingService bookingService, UserService userService,
                               LocationService locationService) {
        this.bookingService = bookingService;
        this.userService = userService;
        this.locationService = locationService;
    }

    @GetMapping
    public String dashboard(Principal principal, Model model) {
        User me = userService.getByEmail(principal.getName());
        Booking active = bookingService.findActiveForPassenger(me).orElse(null);
        model.addAttribute("activeRide", active);
        if (active != null && active.getDriver() != null) {
            model.addAttribute("activeDriverProfile", userService.getDriverProfile(active.getDriver()));
        }
        model.addAttribute("flow", BookingStatus.flow());
        model.addAttribute("recentRides", bookingService.recentForPassenger(me));
        model.addAttribute("locations", locationService.findAll());
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("completedRides", bookingService.completedCountForPassenger(me));
        model.addAttribute("totalSpent", bookingService.totalSpentForPassenger(me));
        model.addAttribute("totalKm", bookingService.totalDistanceForPassenger(me));
        model.addAttribute("onlineDrivers", bookingService.totalOnlineDrivers());
        model.addAttribute("availableByVehicle", bookingService.onlineDriversByVehicleType());
        if (!model.containsAttribute("bookingForm")) {
            model.addAttribute("bookingForm", new BookingForm());
        }
        return "passenger/dashboard";
    }

    @PostMapping("/book")
    public String book(@ModelAttribute BookingForm form, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            Booking booking = bookingService.createBooking(me, form.getPickup(), form.getDrop(),
                    form.getVehicleType(), form.getPaymentMethod());
            redirect.addFlashAttribute("success", "Ride requested! We're finding a driver for you.");
            return "redirect:/passenger/rides/" + booking.getId();
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("bookingForm", form);
            return "redirect:/passenger";
        }
    }

    @GetMapping("/rides/{id}")
    public String ride(@PathVariable Long id, Principal principal, Model model) {
        User me = userService.getByEmail(principal.getName());
        Booking booking = bookingService.getForPassenger(id, me);
        model.addAttribute("ride", booking);
        model.addAttribute("flow", BookingStatus.flow());
        model.addAttribute("payment", bookingService.paymentFor(booking).orElse(null));
        if (booking.getDriver() != null) {
            model.addAttribute("driverProfile", userService.getDriverProfile(booking.getDriver()));
        }
        return "passenger/ride";
    }

    @PostMapping("/rides/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            bookingService.cancelByPassenger(id, me);
            redirect.addFlashAttribute("success", "Your ride has been cancelled.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/passenger/rides/" + id;
    }

    @GetMapping("/history")
    public String history(Principal principal, Model model) {
        User me = userService.getByEmail(principal.getName());
        model.addAttribute("rides", bookingService.historyForPassenger(me));
        return "passenger/history";
    }
}
