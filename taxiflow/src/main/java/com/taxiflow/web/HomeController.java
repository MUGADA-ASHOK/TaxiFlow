package com.taxiflow.web;

import com.taxiflow.model.VehicleType;
import com.taxiflow.service.FareCalculator;
import com.taxiflow.service.LocationService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final LocationService locationService;
    private final FareCalculator fareCalculator;

    public HomeController(LocationService locationService, FareCalculator fareCalculator) {
        this.locationService = locationService;
        this.fareCalculator = fareCalculator;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("locations", locationService.findAll());
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("baseFare", (int) fareCalculator.getBaseFare());
        model.addAttribute("ratePerKm", (int) fareCalculator.getRatePerKm());
        return "index";
    }

    /** "My dashboard" link: sends the user to the dashboard for their role. */
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        if (auth == null) return "redirect:/login";
        for (GrantedAuthority a : auth.getAuthorities()) {
            switch (a.getAuthority()) {
                case "ROLE_ADMIN": return "redirect:/admin";
                case "ROLE_DRIVER": return "redirect:/driver";
                case "ROLE_PASSENGER": return "redirect:/passenger";
                default: break;
            }
        }
        return "redirect:/";
    }
}
