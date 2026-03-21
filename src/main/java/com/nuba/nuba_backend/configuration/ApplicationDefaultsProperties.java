package com.nuba.nuba_backend.configuration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Centralized application defaults used to bootstrap new users and
 * to keep business rules explicit in configuration.
 */
@Validated
@ConfigurationProperties(prefix = "nuba.defaults")
@Getter
@Setter
public class ApplicationDefaultsProperties {

    /**
     * Business time zone used to derive dates and defaults consistently across the application.
     */
    @NotBlank
    private String businessTimeZone = "Europe/Madrid";

    /**
     * Default target minutes assigned to newly created users from Monday to Friday.
     */
    @PositiveOrZero
    private int defaultWeekdayGoalMinutes = 480;

    /**
     * Default target minutes assigned to newly created users on weekends.
     */
    @PositiveOrZero
    private int defaultWeekendGoalMinutes = 0;

    /**
     * Whether new users should start with a single shared weekday duration.
     */
    private boolean sameHoursEachDayByDefault = true;
}
