package com.taxiflow.web;

import com.taxiflow.model.Booking;
import com.taxiflow.model.DriverProfile;
import com.taxiflow.model.User;
import com.taxiflow.service.BookingException;
import com.taxiflow.service.BookingService;
import com.taxiflow.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/driver")
public class DriverController {

    private final BookingService bookingService;
    private final UserService userService;

    public DriverController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }

    @GetMapping
    public String dashboard(Principal principal, Model model) {
        User me = userService.getByEmail(principal.getName());
        DriverProfile profile = userService.getDriverProfile(me);
        Booking active = bookingService.findActiveForDriver(me).orElse(null);
        model.addAttribute("profile", profile);
        model.addAttribute("activeRide", active);
        model.addAttribute("requests", bookingService.availableRequestsFor(profile));
        model.addAttribute("recentTrips", bookingService.recentForDriver(me));
        model.addAttribute("todayEarnings", bookingService.todayEarningsForDriver(me));
        model.addAttribute("earnings", bookingService.earningsForDriver(me));
        model.addAttribute("completedTrips", bookingService.completedTripsForDriver(me));
        model.addAttribute("totalKm", bookingService.totalDistanceForDriver(me));
        return "driver/dashboard";
    }

    @PostMapping("/status")
    public String setOnline(@RequestParam boolean online, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            userService.setOnline(me, online);
            redirect.addFlashAttribute("success", online
                    ? "You are online. New ride requests will appear below."
                    : "You are offline.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/driver";
    }

    @PostMapping("/requests/{id}/accept")
    public String accept(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            bookingService.accept(id, me);
            redirect.addFlashAttribute("success", "Ride accepted. Head to the pickup point.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (org.springframework.orm.ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "Another driver accepted this ride first.");
        }
        return "redirect:/driver";
    }

    @PostMapping("/requests/{id}/reject")
    public String reject(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            bookingService.reject(id, me);
            redirect.addFlashAttribute("success", "Request skipped.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/driver";
    }

    @PostMapping("/rides/{id}/advance")
    public String advance(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.getByEmail(principal.getName());
        try {
            Booking b = bookingService.advance(id, me);
            redirect.addFlashAttribute("success", switch (b.getStatus()) {
                case DRIVER_ARRIVING -> "Passenger notified that you have arrived.";
                case IN_PROGRESS -> "Trip started. Drive safe!";
                case COMPLETED -> "Trip completed. ₹" + b.getFare().toPlainString() + " added to your earnings.";
                default -> "Ride updated.";
            });
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/driver";
    }

    @GetMapping("/history")
    public String history(Principal principal, Model model) {
        User me = userService.getByEmail(principal.getName());
        model.addAttribute("rides", bookingService.historyForDriver(me));
        model.addAttribute("earnings", bookingService.earningsForDriver(me));
        model.addAttribute("completedTrips", bookingService.completedTripsForDriver(me));
        return "driver/history";
    }
}
