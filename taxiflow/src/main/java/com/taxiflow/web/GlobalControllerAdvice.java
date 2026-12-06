package com.taxiflow.web;

import com.taxiflow.model.User;
import com.taxiflow.repository.UserRepository;
import com.taxiflow.service.BookingException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.security.Principal;

@ControllerAdvice(annotations = org.springframework.stereotype.Controller.class)
public class GlobalControllerAdvice {

    private final UserRepository userRepository;

    public GlobalControllerAdvice(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Makes the logged-in user available to every page (for the navbar). */
    @ModelAttribute("currentUser")
    public User currentUser(Principal principal) {
        if (principal == null) return null;
        return userRepository.findByEmailIgnoreCase(principal.getName()).orElse(null);
    }

    /** A page was opened for something that does not exist or is not yours. */
    @ExceptionHandler(BookingException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBookingException(BookingException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error";
    }
}
