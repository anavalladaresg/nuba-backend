package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A paused interval inside a work session.
 */
@Entity
@Table(name = "break_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BreakSession {

    /**
     * Internal primary key for the break row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Session that owns this break interval.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_session_id", nullable = false)
    private WorkSession workSession;

    /**
     * Logical category of break.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "break_type", nullable = false, length = 20)
    private BreakType breakType;

    /**
     * Timestamp when the break started.
     */
    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    /**
     * Timestamp when the break ended, if already closed.
     */
    @Column(name = "end_time")
    private OffsetDateTime endTime;

    /**
     * Total duration of the break in minutes.
     */
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /**
     * Creation timestamp for the break row.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Last modification timestamp for the break row.
     */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * Creates a newly opened break attached to the provided work session.
     */
    public static BreakSession start(WorkSession workSession, BreakType breakType, OffsetDateTime startTime) {
        BreakSession breakSession = new BreakSession();
        breakSession.workSession = workSession;
        breakSession.breakType = breakType;
        breakSession.startTime = startTime;
        breakSession.durationMinutes = 0;
        breakSession.createdAt = startTime;
        breakSession.updatedAt = startTime;
        return breakSession;
    }

    /**
     * Returns whether the break is still open.
     */
    public boolean isOpen() {
        return endTime == null;
    }

    /**
     * Closes the break with its final end time and duration.
     */
    public void complete(OffsetDateTime endTime, int durationMinutes) {
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.updatedAt = endTime;
    }

    /**
     * Replaces the persisted interval after a manual edit.
     */
    public void applyManualCorrection(
            BreakType breakType,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            int durationMinutes,
            OffsetDateTime now
    ) {
        this.breakType = breakType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.updatedAt = now;
    }
}
