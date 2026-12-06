package com.taxiflow.web;

import com.taxiflow.model.BookingStatus;
import com.taxiflow.model.Role;
import com.taxiflow.model.User;
import com.taxiflow.service.BookingException;
import com.taxiflow.service.BookingService;
import com.taxiflow.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final BookingService bookingService;
    private final UserService userService;

    public AdminController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", bookingService.stats());
        model.addAttribute("todayRevenue", bookingService.todayRevenue());
        model.addAttribute("activeRides", bookingService.activeBookings());
        model.addAttribute("onlineDrivers", bookingService.onlineDriverProfiles());
        model.addAttribute("pendingDrivers", bookingService.pendingVerificationProfiles());
        model.addAttribute("recentBookings", bookingService.recentBookings());
        return "admin/dashboard";
    }

    @GetMapping("/passengers")
    public String passengers(Model model) {
        model.addAttribute("passengers", userService.findByRole(Role.PASSENGER));
        return "admin/passengers";
    }

    @GetMapping("/drivers")
    public String drivers(Model model) {
        model.addAttribute("drivers", userService.findAllDrivers());
        return "admin/drivers";
    }

    @GetMapping("/bookings")
    public String bookings(@RequestParam(required = false) BookingStatus status, Model model) {
        model.addAttribute("bookings", bookingService.allBookings(status));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("selectedStatus", status);
        return "admin/bookings";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, @RequestParam(defaultValue = "/admin/passengers") String back,
                             RedirectAttributes redirect) {
        try {
            User u = userService.toggleEnabled(id);
            redirect.addFlashAttribute("success",
                    u.getFullName() + (u.isEnabled() ? " has been enabled." : " has been disabled."));
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/drivers/{id}/verify")
    public String verify(@PathVariable Long id, @RequestParam(defaultValue = "/admin/drivers") String back,
                         RedirectAttributes redirect) {
        try {
            var p = userService.toggleVerified(id);
            redirect.addFlashAttribute("success", p.getUser().getFullName()
                    + (p.isVerified() ? " is now verified." : " is no longer verified."));
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/drivers/{id}/suspend")
    public String suspend(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            var p = userService.toggleSuspended(id);
            redirect.addFlashAttribute("success", p.getUser().getFullName()
                    + (p.isSuspended() ? " has been suspended." : "'s suspension has been lifted."));
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/drivers";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id, @RequestParam(defaultValue = "/admin/bookings") String back,
                                RedirectAttributes redirect) {
        try {
            bookingService.cancelByAdmin(id);
            redirect.addFlashAttribute("success", "Booking #" + id + " has been cancelled.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + safeBack(back);
    }

    /** Only allow redirects back into the admin area. */
    private String safeBack(String back) {
        return back != null && back.startsWith("/admin") ? back : "/admin";
    }
}
