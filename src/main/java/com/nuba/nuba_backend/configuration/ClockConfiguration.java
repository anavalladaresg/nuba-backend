package com.nuba.nuba_backend.configuration;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides time-related beans so time calculations can be tested deterministically.
 */
@Configuration
public class ClockConfiguration {

    /**
     * Provides the application clock in UTC so time calculations remain testable and predictable.
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Exposes the configured business time zone as a bean reused by scheduling and work-session logic.
     */
    @Bean
    public ZoneId businessZoneId(ApplicationDefaultsProperties applicationDefaultsProperties) {
        return ZoneId.of(applicationDefaultsProperties.getBusinessTimeZone());
    }
}
