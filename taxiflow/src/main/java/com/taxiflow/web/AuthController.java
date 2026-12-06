package com.taxiflow.web;

import com.taxiflow.dto.DriverRegistrationForm;
import com.taxiflow.dto.PassengerRegistrationForm;
import com.taxiflow.model.VehicleType;
import com.taxiflow.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/dashboard";
        }
        return "auth/login";
    }

    @GetMapping("/register/passenger")
    public String passengerForm(Model model) {
        model.addAttribute("form", new PassengerRegistrationForm());
        return "auth/register-passenger";
    }

    @PostMapping("/register/passenger")
    public String registerPassenger(@Valid @ModelAttribute("form") PassengerRegistrationForm form,
                                    BindingResult result) {
        if (!result.hasFieldErrors("email") && userService.emailExists(form.getEmail())) {
            result.rejectValue("email", "duplicate", "An account with this email already exists");
        }
        if (result.hasErrors()) {
            return "auth/register-passenger";
        }
        userService.registerPassenger(form);
        return "redirect:/login?registered";
    }

    @GetMapping("/register/driver")
    public String driverForm(Model model) {
        model.addAttribute("form", new DriverRegistrationForm());
        model.addAttribute("vehicleTypes", VehicleType.values());
        return "auth/register-driver";
    }

    @PostMapping("/register/driver")
    public String registerDriver(@Valid @ModelAttribute("form") DriverRegistrationForm form,
                                 BindingResult result, Model model) {
        if (!result.hasFieldErrors("email") && userService.emailExists(form.getEmail())) {
            result.rejectValue("email", "duplicate", "An account with this email already exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("vehicleTypes", VehicleType.values());
            return "auth/register-driver";
        }
        userService.registerDriver(form);
        return "redirect:/login?driverRegistered";
    }
}
