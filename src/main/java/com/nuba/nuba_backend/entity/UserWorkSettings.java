package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Stores per-user configuration that affects working-time rules.
 */
@Entity
@Table(
        name = "user_work_settings",
        uniqueConstraints = @UniqueConstraint(name = "user_work_settings_user_id_key", columnNames = "user_id")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserWorkSettings {

    /**
     * Internal primary key for the settings row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * User that owns this settings record.
     */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    /**
     * Whether the user expects a shared weekday schedule instead of day-specific durations.
     */
    @Column(name = "same_hours_every_day", nullable = false)
    private boolean sameHoursEveryDay;

    /**
     * Shared weekday default, present only when all weekdays use the same duration.
     */
    @Column(name = "default_daily_minutes")
    private Integer defaultDailyMinutes;

    /**
     * Whether lunch breaks should count as working time in future calculations.
     */
    @Column(name = "lunch_counts_as_work_time", nullable = false)
    private boolean lunchCountsAsWorkTime;

    /**
     * UI preference kept here until frontend-facing settings are separated further.
     */
    @Column(name = "dark_mode_enabled", nullable = false)
    private boolean darkModeEnabled;

    /**
     * Creation timestamp for the settings row.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Last modification timestamp for the settings row.
     */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * Creates the initial settings row for a freshly bootstrapped user.
     */
    public static UserWorkSettings create(
            AppUser user,
            boolean sameHoursEveryDay,
            Integer defaultDailyMinutes,
            boolean lunchCountsAsWorkTime,
            boolean darkModeEnabled,
            OffsetDateTime now
    ) {
        UserWorkSettings settings = new UserWorkSettings();
        settings.user = user;
        settings.sameHoursEveryDay = sameHoursEveryDay;
        settings.defaultDailyMinutes = defaultDailyMinutes;
        settings.lunchCountsAsWorkTime = lunchCountsAsWorkTime;
        settings.darkModeEnabled = darkModeEnabled;
        settings.createdAt = now;
        settings.updatedAt = now;
        return settings;
    }

    /**
     * Updates the settings values controlled by the current API.
     */
    public void update(boolean sameHoursEveryDay, Integer defaultDailyMinutes, OffsetDateTime now) {
        this.sameHoursEveryDay = sameHoursEveryDay;
        this.defaultDailyMinutes = defaultDailyMinutes;
        this.updatedAt = now;
    }

    /**
     * Refreshes only the shared weekday default after daily goals were recalculated.
     */
    public void updateDefaultDailyMinutes(Integer defaultDailyMinutes, OffsetDateTime now) {
        this.defaultDailyMinutes = defaultDailyMinutes;
        this.updatedAt = now;
    }
}
