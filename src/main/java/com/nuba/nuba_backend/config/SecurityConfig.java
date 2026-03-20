package com.nuba.nuba_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Temporary security configuration for Step 1 (DB connection setup).
 *
 * All requests are permitted without authentication so that the
 * /actuator/health endpoint is accessible for connection verification.
 *
 * TODO: Replace this class entirely in Step 2 when Clerk authentication
 *       is integrated. At that point, swap permitAll() for proper JWT
 *       validation and role-based access control.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for stateless REST API (no browser sessions)
            .csrf(AbstractHttpConfigurer::disable)
            // Permit all requests — no auth required yet
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }
}
