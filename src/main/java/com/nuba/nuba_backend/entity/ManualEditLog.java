package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Audit log for manual corrections applied to tracked work.
 */
@Entity
@Table(name = "manual_edit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ManualEditLog {

    /**
     * Internal primary key for the audit row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Session affected by the manual correction.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_session_id", nullable = false)
    private WorkSession workSession;

    /**
     * User that performed or owns the correction.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /**
     * Logical name of the field that was adjusted.
     */
    @Column(name = "field_changed", nullable = false, length = 100)
    private String fieldChanged;

    /**
     * Previous serialized value before the correction.
     */
    @Column(name = "old_value", columnDefinition = "text")
    private String oldValue;

    /**
     * New serialized value after the correction.
     */
    @Column(name = "new_value", columnDefinition = "text")
    private String newValue;

    /**
     * Optional human-readable reason for the correction.
     */
    @Column(name = "reason", columnDefinition = "text")
    private String reason;

    /**
     * Timestamp when the correction was applied.
     */
    @Column(name = "edited_at", nullable = false)
    private OffsetDateTime editedAt;

    /**
     * Creates an audit entry for a manual correction applied to a work session.
     */
    public static ManualEditLog create(
            WorkSession workSession,
            AppUser user,
            String fieldChanged,
            String oldValue,
            String newValue,
            String reason,
            OffsetDateTime editedAt
    ) {
        ManualEditLog manualEditLog = new ManualEditLog();
        manualEditLog.workSession = workSession;
        manualEditLog.user = user;
        manualEditLog.fieldChanged = fieldChanged;
        manualEditLog.oldValue = oldValue;
        manualEditLog.newValue = newValue;
        manualEditLog.reason = reason;
        manualEditLog.editedAt = editedAt;
        return manualEditLog;
    }
}
