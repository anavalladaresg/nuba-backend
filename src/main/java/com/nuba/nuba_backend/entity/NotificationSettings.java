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
 * Notification preferences stored independently from other user settings.
 */
@Entity
@Table(
        name = "notification_settings",
        uniqueConstraints = @UniqueConstraint(name = "notification_settings_user_id_key", columnNames = "user_id")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationSettings {

    /**
     * Internal primary key for the settings row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * User that owns this notification preference record.
     */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    /**
     * Master switch for the reminder engine.
     */
    @Column(name = "smart_reminders_enabled", nullable = false)
    private boolean smartRemindersEnabled;

    /**
     * Whether start reminders are enabled.
     */
    @Column(name = "remind_start", nullable = false)
    private boolean remindStart;

    /**
     * Whether pause reminders are enabled.
     */
    @Column(name = "remind_pause", nullable = false)
    private boolean remindPause;

    /**
     * Whether stop reminders are enabled.
     */
    @Column(name = "remind_stop", nullable = false)
    private boolean remindStop;

    /**
     * Creation timestamp for the notification-settings row.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Last modification timestamp for the notification-settings row.
     */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * Creates the default notification preference set for a newly bootstrapped user.
     */
    public static NotificationSettings create(AppUser user, OffsetDateTime now) {
        NotificationSettings settings = new NotificationSettings();
        settings.user = user;
        settings.smartRemindersEnabled = true;
        settings.remindStart = true;
        settings.remindPause = true;
        settings.remindStop = true;
        settings.createdAt = now;
        settings.updatedAt = now;
        return settings;
    }

    /**
     * Updates the persisted reminder preferences for the owning user.
     */
    public void update(
            boolean smartRemindersEnabled,
            boolean remindStart,
            boolean remindPause,
            boolean remindStop,
            OffsetDateTime now
    ) {
        this.smartRemindersEnabled = smartRemindersEnabled;
        this.remindStart = remindStart;
        this.remindPause = remindPause;
        this.remindStop = remindStop;
        this.updatedAt = now;
    }
}
