package com.taxiflow.service;

import com.taxiflow.dto.DriverRegistrationForm;
import com.taxiflow.dto.PassengerRegistrationForm;
import com.taxiflow.model.DriverProfile;
import com.taxiflow.model.Role;
import com.taxiflow.model.User;
import com.taxiflow.repository.DriverProfileRepository;
import com.taxiflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       DriverProfileRepository driverProfileRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.driverProfileRepository = driverProfileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Used by Spring Security at login. Disabled accounts are refused. */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No account for " + email));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(email.trim());
    }

    @Transactional
    public User registerPassenger(PassengerRegistrationForm form) {
        return userRepository.save(newUser(form, Role.PASSENGER));
    }

    @Transactional
    public DriverProfile registerDriver(DriverRegistrationForm form) {
        User user = userRepository.save(newUser(form, Role.DRIVER));
        DriverProfile profile = new DriverProfile(user,
                form.getLicenceNumber().trim().toUpperCase(),
                form.getVehicleType(),
                form.getVehicleNumber().trim().toUpperCase(),
                form.getVehicleModel().trim());
        return driverProfileRepository.save(profile);
    }

    private User newUser(PassengerRegistrationForm form, Role role) {
        if (emailExists(form.getEmail())) {
            throw new BookingException("An account with this email already exists");
        }
        return new User(form.getFullName().trim(),
                form.getEmail().trim().toLowerCase(),
                form.getPhone().trim(),
                passwordEncoder.encode(form.getPassword()),
                role);
    }

    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BookingException("User not found"));
    }

    public DriverProfile getDriverProfile(User driver) {
        return driverProfileRepository.findByUser(driver)
                .orElseThrow(() -> new BookingException("Driver profile not found"));
    }

    public List<User> findByRole(Role role) {
        return userRepository.findByRoleOrderByCreatedAtDesc(role);
    }

    public List<DriverProfile> findAllDrivers() {
        return driverProfileRepository.findAllByOrderByIdDesc();
    }

    /** Admin: enable or disable a passenger or driver account. */
    @Transactional
    public User toggleEnabled(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BookingException("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new BookingException("Admin accounts cannot be disabled");
        }
        user.setEnabled(!user.isEnabled());
        if (!user.isEnabled() && user.getRole() == Role.DRIVER) {
            driverProfileRepository.findByUser(user).ifPresent(p -> p.setOnline(false));
        }
        return user;
    }

    /** Admin: mark a driver's documents as verified (or un-verify). */
    @Transactional
    public DriverProfile toggleVerified(Long profileId) {
        DriverProfile profile = findProfile(profileId);
        profile.setVerified(!profile.isVerified());
        if (!profile.isVerified()) profile.setOnline(false);
        return profile;
    }

    /** Admin: suspend a driver (or lift the suspension). */
    @Transactional
    public DriverProfile toggleSuspended(Long profileId) {
        DriverProfile profile = findProfile(profileId);
        profile.setSuspended(!profile.isSuspended());
        if (profile.isSuspended()) profile.setOnline(false);
        return profile;
    }

    /** Driver: go online or offline. Only verified, active drivers can go online. */
    @Transactional
    public DriverProfile setOnline(User driver, boolean online) {
        DriverProfile profile = getDriverProfile(driver);
        if (online && !profile.isVerified()) {
            throw new BookingException("Your account is waiting for admin verification");
        }
        if (online && profile.isSuspended()) {
            throw new BookingException("Your account is suspended. Please contact the admin");
        }
        profile.setOnline(online);
        return profile;
    }

    private DriverProfile findProfile(Long id) {
        return driverProfileRepository.findById(id)
                .orElseThrow(() -> new BookingException("Driver not found"));
    }
}
