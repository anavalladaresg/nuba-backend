package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A workday session started by a user.
 */
@Entity
@Table(name = "work_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkSession {

    /**
     * Internal primary key for the work session.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * User that owns the session.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /**
     * Business date to which this session belongs.
     */
    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    /**
     * Timestamp when the session became active.
     */
    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    /**
     * Timestamp when the session was completed, if already closed.
     */
    @Column(name = "end_time")
    private OffsetDateTime endTime;

    /**
     * Current lifecycle state of the session.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private WorkSessionStatus status;

    /**
     * Target minutes that applied on the session's business date.
     */
    @Column(name = "goal_minutes", nullable = false)
    private int goalMinutes;

    /**
     * Productive minutes accumulated so far.
     */
    @Column(name = "worked_minutes", nullable = false)
    private int workedMinutes;

    /**
     * Break minutes accumulated so far.
     */
    @Column(name = "break_minutes", nullable = false)
    private int breakMinutes;

    /**
     * Minutes above the target, stored explicitly for reporting workflows.
     */
    @Column(name = "extra_minutes", nullable = false)
    private int extraMinutes;

    /**
     * Free-form notes associated with the session.
     */
    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    /**
     * Creation timestamp for the session row.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Last modification timestamp for the session row.
     */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * Break intervals captured during the session.
     */
    @OneToMany(mappedBy = "workSession", fetch = FetchType.LAZY)
    private List<BreakSession> breakSessions = new ArrayList<>();

    /**
     * Manual corrections recorded against the session.
     */
    @OneToMany(mappedBy = "workSession", fetch = FetchType.LAZY)
    private List<ManualEditLog> manualEditLogs = new ArrayList<>();

    /**
     * Creates a newly started active session for the given business date.
     */
    public static WorkSession start(AppUser user, LocalDate workDate, OffsetDateTime startTime, int goalMinutes) {
        WorkSession workSession = new WorkSession();
        workSession.user = user;
        workSession.workDate = workDate;
        workSession.startTime = startTime;
        workSession.status = WorkSessionStatus.ACTIVE;
        workSession.goalMinutes = goalMinutes;
        workSession.workedMinutes = 0;
        workSession.breakMinutes = 0;
        workSession.extraMinutes = 0;
        workSession.createdAt = startTime;
        workSession.updatedAt = startTime;
        return workSession;
    }

    /**
     * Returns whether the session is still considered open by lifecycle rules.
     */
    public boolean isOpen() {
        return status == WorkSessionStatus.ACTIVE || status == WorkSessionStatus.PAUSED;
    }

    /**
     * Returns whether the session is currently active and not inside a break.
     */
    public boolean isActive() {
        return status == WorkSessionStatus.ACTIVE;
    }

    /**
     * Returns whether the session is currently paused by an open break.
     */
    public boolean isPaused() {
        return status == WorkSessionStatus.PAUSED;
    }

    /**
     * Marks the session as paused without closing it.
     */
    public void pause(OffsetDateTime now) {
        this.status = WorkSessionStatus.PAUSED;
        this.updatedAt = now;
    }

    /**
     * Marks the session as active again after a break finishes.
     */
    public void resume(OffsetDateTime now) {
        this.status = WorkSessionStatus.ACTIVE;
        this.updatedAt = now;
    }

    /**
     * Completes the session lifecycle at the provided timestamp.
     */
    public void complete(OffsetDateTime endTime) {
        this.endTime = endTime;
        this.status = WorkSessionStatus.COMPLETED;
        this.updatedAt = endTime;
    }

    /**
     * Updates the denormalized minute counters kept on the session row.
     */
    public void refreshComputedMinutes(int workedMinutes, int breakMinutes, int extraMinutes, OffsetDateTime now) {
        this.workedMinutes = workedMinutes;
        this.breakMinutes = breakMinutes;
        this.extraMinutes = extraMinutes;
        this.updatedAt = now;
    }

    /**
     * Applies a manual correction and persists the recalculated session shape.
     */
    public void applyManualCorrection(
            LocalDate workDate,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            int goalMinutes,
            int workedMinutes,
            int breakMinutes,
            int extraMinutes,
            String notes,
            OffsetDateTime now
    ) {
        this.workDate = workDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.goalMinutes = goalMinutes;
        this.workedMinutes = workedMinutes;
        this.breakMinutes = breakMinutes;
        this.extraMinutes = extraMinutes;
        this.notes = notes;
        this.status = WorkSessionStatus.EDITED;
        this.updatedAt = now;
    }
}
