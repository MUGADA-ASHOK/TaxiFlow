package com.taxiflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PassengerRegistrationForm {

    @NotBlank(message = "Please enter your name")
    @Size(max = 100)
    private String fullName;

    @NotBlank(message = "Please enter your email")
    @Email(message = "Please enter a valid email")
    private String email;

    @NotBlank(message = "Please enter your phone number")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a 10-digit mobile number")
    private String phone;

    @NotBlank(message = "Please choose a password")
    @Size(min = 6, max = 64, message = "Password must be at least 6 characters")
    private String password;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
