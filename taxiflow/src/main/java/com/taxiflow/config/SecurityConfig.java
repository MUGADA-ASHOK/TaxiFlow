package com.taxiflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register/**", "/error",
                        "/css/**", "/js/**", "/favicon.ico",
                        "/api/locations", "/api/fare",
                        "/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/passenger/**", "/api/passenger/**").hasRole("PASSENGER")
                .requestMatchers("/driver/**", "/api/driver/**").hasRole("DRIVER")
                .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(roleBasedSuccessHandler())
                .failureHandler(failureHandler())
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        return http.build();
    }

    /** After login, send each role to its own dashboard. */
    private AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {
            Set<String> roles = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toSet());
            String target = roles.contains("ROLE_ADMIN") ? "/admin"
                    : roles.contains("ROLE_DRIVER") ? "/driver"
                    : "/passenger";
            response.sendRedirect(request.getContextPath() + target);
        };
    }

    /** Show a specific message when an admin has disabled the account. */
    private AuthenticationFailureHandler failureHandler() {
        return (request, response, exception) -> {
            String target = exception instanceof DisabledException ? "/login?disabled" : "/login?error";
            response.sendRedirect(request.getContextPath() + target);
        };
    }
}
