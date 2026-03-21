package com.nuba.nuba_backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuba.nuba_backend.dto.PauseWorkSessionRequest;
import com.nuba.nuba_backend.dto.UpdateBreakSessionRequest;
import com.nuba.nuba_backend.dto.UpdateWorkSessionRequest;
import com.nuba.nuba_backend.dto.WorkSessionDetailResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.ManualEditLog;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.entity.WorkSessionStatus;
import com.nuba.nuba_backend.exception.BusinessRuleViolationException;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.exception.ResourceNotFoundException;
import com.nuba.nuba_backend.mapper.WorkSessionMapper;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles state-changing use cases for work sessions and their manual corrections.
 */
@Service
@RequiredArgsConstructor
public class WorkSessionService {

    private static final EnumSet<WorkSessionStatus> OPEN_STATUSES =
            EnumSet.of(WorkSessionStatus.ACTIVE, WorkSessionStatus.PAUSED);

    private final CurrentAppUserService currentAppUserService;
    private final AppUserRepository appUserRepository;
    private final WorkSessionRepository workSessionRepository;
    private final BreakSessionRepository breakSessionRepository;
    private final ManualEditLogRepository manualEditLogRepository;
    private final UserWorkSettingsRepository userWorkSettingsRepository;
    private final WorkTargetService workTargetService;
    private final WorkTimeCalculationService workTimeCalculationService;
    private final WorkSessionProjectionService workSessionProjectionService;
    private final WorkSessionMapper workSessionMapper;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final ZoneId businessZoneId;

    /**
     * Starts a new active session when the user has no other open session.
     */
    @Transactional
    public WorkSessionResponse startWorkSession() {
        AppUser appUser = getLockedCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());

        if (workSessionRepository.findFirstByUserIdAndStatusInOrderByStartTimeDesc(appUser.getId(), OPEN_STATUSES).isPresent()) {
            throw new BusinessRuleViolationException("The current user already has an active work session.");
        }

        OffsetDateTime now = currentTime();
        LocalDate businessDate = toBusinessDate(now);
        WorkTargetSnapshot targetSnapshot = workTargetService.resolveTarget(appUser, businessDate);

        WorkSession workSession = workSessionRepository.save(WorkSession.start(
                appUser,
                businessDate,
                now,
                targetSnapshot.targetMinutes()
        ));

        return workSessionProjectionService.toSessionResponse(
                workSession,
                List.of(),
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );
    }

    /**
     * Pauses the currently active session and opens a new break interval.
     */
    @Transactional
    public WorkSessionResponse pauseWorkSession(PauseWorkSessionRequest request) {
        AppUser appUser = getLockedCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        WorkSession workSession = getRequiredOpenSession(appUser.getId());

        if (!workSession.isActive()) {
            throw new BusinessRuleViolationException("Only an active work session can be paused.");
        }

        if (breakSessionRepository.findByWorkSessionIdAndEndTimeIsNull(workSession.getId()).isPresent()) {
            throw new PersistenceOperationException("The current work session already contains an open break.");
        }

        OffsetDateTime now = currentTime();
        breakSessionRepository.save(BreakSession.start(workSession, request.breakType(), now));
        workSession.pause(now);

        List<BreakSession> breaks = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSession.getId());
        refreshComputedMinutes(workSession, breaks, userWorkSettings, now);

        return workSessionProjectionService.toSessionResponse(
                workSession,
                breaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );
    }

    /**
     * Closes the currently open break and resumes the paused work session.
     */
    @Transactional
    public WorkSessionResponse resumeWorkSession() {
        AppUser appUser = getLockedCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        WorkSession workSession = getRequiredOpenSession(appUser.getId());

        if (!workSession.isPaused()) {
            throw new BusinessRuleViolationException("Only a paused work session can be resumed.");
        }

        List<BreakSession> breaks = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSession.getId());
        BreakSession openBreak = breaks.stream()
                .filter(BreakSession::isOpen)
                .findFirst()
                .orElseThrow(() -> new PersistenceOperationException(
                        "The paused work session does not contain an open break."
                ));

        OffsetDateTime now = currentTime();
        openBreak.complete(
                now,
                workTimeCalculationService.calculateBreakDurationMinutes(openBreak.getStartTime(), now, now)
        );
        workSession.resume(now);
        refreshComputedMinutes(workSession, breaks, userWorkSettings, now);

        return workSessionProjectionService.toSessionResponse(
                workSession,
                breaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );
    }

    /**
     * Stops the currently open session, closing any open break at the same instant if necessary.
     */
    @Transactional
    public WorkSessionResponse stopWorkSession() {
        AppUser appUser = getLockedCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        WorkSession workSession = getRequiredOpenSession(appUser.getId());

        OffsetDateTime now = currentTime();
        List<BreakSession> breaks = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSession.getId());

        if (workSession.isPaused()) {
            BreakSession openBreak = breaks.stream()
                    .filter(BreakSession::isOpen)
                    .findFirst()
                    .orElseThrow(() -> new PersistenceOperationException(
                            "The paused work session does not contain an open break."
                    ));
            openBreak.complete(
                    now,
                    workTimeCalculationService.calculateBreakDurationMinutes(openBreak.getStartTime(), now, now)
            );
        }

        workSession.complete(now);
        refreshComputedMinutes(workSession, breaks, userWorkSettings, now);

        return workSessionProjectionService.toSessionResponse(
                workSession,
                breaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );
    }

    /**
     * Replaces the editable timeline of a closed session and records an audit trail.
     */
    @Transactional
    public WorkSessionDetailResponse updateWorkSession(UUID workSessionId, UpdateWorkSessionRequest request) {
        AppUser appUser = getLockedCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        WorkSession workSession = workSessionRepository.findByIdAndUserIdForUpdate(workSessionId, appUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested work session does not exist."));

        if (workSession.isOpen()) {
            throw new BusinessRuleViolationException("Open work sessions cannot be edited manually.");
        }

        validateRequestedBreakIds(request.breaks());

        OffsetDateTime now = currentTime();
        LocalDate newWorkDate = toBusinessDate(request.startTime());
        WorkTargetSnapshot targetSnapshot = workTargetService.resolveTarget(appUser, newWorkDate);

        List<BreakTimeSpan> requestedBreaks = request.breaks().stream()
                .map(breakRequest -> new BreakTimeSpan(
                        breakRequest.id(),
                        breakRequest.breakType(),
                        breakRequest.startTime(),
                        breakRequest.endTime()
                ))
                .toList();

        WorkSessionComputation updatedComputation = workTimeCalculationService.calculateSession(
                request.startTime(),
                request.endTime(),
                WorkSessionStatus.EDITED,
                targetSnapshot.targetMinutes(),
                requestedBreaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );

        List<BreakSession> existingBreaks = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSessionId);
        List<ManualEditLog> auditLogs = buildAuditLogs(
                workSession,
                appUser,
                request,
                existingBreaks,
                newWorkDate,
                targetSnapshot.targetMinutes(),
                updatedComputation,
                now
        );
        if (auditLogs.isEmpty()) {
            throw new InvalidRequestException("The manual edit does not change the current work session.");
        }

        workSession.applyManualCorrection(
                newWorkDate,
                request.startTime(),
                request.endTime(),
                targetSnapshot.targetMinutes(),
                updatedComputation.workedMinutes(),
                updatedComputation.breakMinutes(),
                updatedComputation.extraMinutes(),
                request.notes(),
                now
        );

        List<BreakSession> updatedBreaks = syncBreaks(workSession, request.breaks(), existingBreaks, now);
        manualEditLogRepository.saveAll(auditLogs);

        return buildDetailResponse(appUser, userWorkSettings, workSession, updatedBreaks, now);
    }

    /**
     * Loads the current user and acquires a pessimistic lock to serialize lifecycle mutations per user.
     */
    private AppUser getLockedCurrentUser() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        return appUserRepository.findByIdForUpdate(appUser.getId())
                .orElseThrow(() -> new PersistenceOperationException("The current user could not be locked."));
    }

    /**
     * Loads the user's work settings or fails if bootstrap invariants were violated.
     */
    private UserWorkSettings getRequiredWorkSettings(UUID userId) {
        return userWorkSettingsRepository.findByUserId(userId)
                .orElseThrow(() -> new PersistenceOperationException("The current user does not have work settings."));
    }

    /**
     * Loads the currently open session for the user or raises a business conflict.
     */
    private WorkSession getRequiredOpenSession(UUID userId) {
        return workSessionRepository.findFirstByUserIdAndStatusInOrderByStartTimeDesc(userId, OPEN_STATUSES)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "The current user does not have an open work session."
                ));
    }

    /**
     * Recalculates the persisted denormalized minute counters on a session after a lifecycle change.
     */
    private void refreshComputedMinutes(
            WorkSession workSession,
            List<BreakSession> breaks,
            UserWorkSettings userWorkSettings,
            OffsetDateTime referenceTime
    ) {
        WorkSessionComputation computation = workSessionProjectionService.calculateSession(
                workSession,
                breaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                referenceTime
        );
        workSession.refreshComputedMinutes(
                computation.workedMinutes(),
                computation.breakMinutes(),
                computation.extraMinutes(),
                referenceTime
        );
    }

    /**
     * Applies the requested break list as the new persisted set for the edited session.
     */
    private List<BreakSession> syncBreaks(
            WorkSession workSession,
            List<UpdateBreakSessionRequest> requestedBreaks,
            List<BreakSession> existingBreaks,
            OffsetDateTime now
    ) {
        Map<UUID, BreakSession> existingById = new HashMap<>();
        for (BreakSession existingBreak : existingBreaks) {
            existingById.put(existingBreak.getId(), existingBreak);
        }

        List<BreakSession> updatedBreaks = new ArrayList<>();
        for (UpdateBreakSessionRequest requestedBreak : requestedBreaks) {
            int durationMinutes = workTimeCalculationService.calculateBreakDurationMinutes(
                    requestedBreak.startTime(),
                    requestedBreak.endTime(),
                    now
            );

            BreakSession breakSession;
            if (requestedBreak.id() == null) {
                breakSession = breakSessionRepository.save(BreakSession.start(
                        workSession,
                        requestedBreak.breakType(),
                        requestedBreak.startTime()
                ));
            } else {
                breakSession = existingById.remove(requestedBreak.id());
                if (breakSession == null) {
                    throw new InvalidRequestException("One of the provided breaks does not belong to the work session.");
                }
            }

            breakSession.applyManualCorrection(
                    requestedBreak.breakType(),
                    requestedBreak.startTime(),
                    requestedBreak.endTime(),
                    durationMinutes,
                    now
            );
            updatedBreaks.add(breakSession);
        }

        if (!existingById.isEmpty()) {
            breakSessionRepository.deleteAll(existingById.values());
        }

        return updatedBreaks.stream()
                .sorted(java.util.Comparator.comparing(BreakSession::getStartTime))
                .toList();
    }

    /**
     * Builds the updated detail response returned after a manual correction.
     */
    private WorkSessionDetailResponse buildDetailResponse(
            AppUser appUser,
            UserWorkSettings userWorkSettings,
            WorkSession workSession,
            List<BreakSession> sessionBreaks,
            OffsetDateTime referenceTime
    ) {
        List<WorkSession> daySessions = workSessionRepository.findAllByUserIdAndWorkDateOrderByStartTimeAsc(
                appUser.getId(),
                workSession.getWorkDate()
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(daySessions);
        breaksBySessionId.put(workSession.getId(), sessionBreaks);
        WorkSessionResponse sessionResponse = workSessionProjectionService.toSessionResponses(
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        referenceTime
                ).stream()
                .filter(response -> response.id().equals(workSession.getId()))
                .findFirst()
                .orElseThrow(() -> new PersistenceOperationException(
                        "The edited work session could not be projected."
                ));

        return new WorkSessionDetailResponse(
                sessionResponse,
                workSessionProjectionService.buildDaySummary(
                        appUser,
                        workSession.getWorkDate(),
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        referenceTime
                ),
                workSessionProjectionService.toBreakResponses(sessionBreaks, referenceTime),
                workSessionProjectionService.buildTimeline(daySessions, breaksBySessionId),
                manualEditLogRepository.findAllByWorkSessionIdOrderByEditedAtDesc(workSession.getId()).stream()
                        .map(workSessionMapper::toResponse)
                        .toList()
        );
    }

    /**
     * Loads all breaks for the supplied sessions and groups them by session id.
     */
    private Map<UUID, List<BreakSession>> loadBreaksBySessionId(List<WorkSession> workSessions) {
        if (workSessions.isEmpty()) {
            return new HashMap<>();
        }

        List<UUID> sessionIds = workSessions.stream().map(WorkSession::getId).toList();
        Map<UUID, List<BreakSession>> groupedBreaks = new HashMap<>();
        for (BreakSession breakSession : breakSessionRepository.findAllByWorkSessionIdInOrderByStartTimeAsc(sessionIds)) {
            groupedBreaks.computeIfAbsent(breakSession.getWorkSession().getId(), ignored -> new ArrayList<>()).add(breakSession);
        }
        return groupedBreaks;
    }

    /**
     * Ensures the request does not reference the same persisted break twice.
     */
    private void validateRequestedBreakIds(List<UpdateBreakSessionRequest> requestedBreaks) {
        Set<UUID> seenBreakIds = new HashSet<>();
        for (UpdateBreakSessionRequest requestedBreak : requestedBreaks) {
            if (requestedBreak.id() != null && !seenBreakIds.add(requestedBreak.id())) {
                throw new InvalidRequestException("A break can only appear once in the manual-edit request.");
            }
        }
    }

    /**
     * Compares the current state against the intended edited state and creates audit log entries.
     */
    private List<ManualEditLog> buildAuditLogs(
            WorkSession workSession,
            AppUser appUser,
            UpdateWorkSessionRequest request,
            List<BreakSession> existingBreaks,
            LocalDate newWorkDate,
            int newGoalMinutes,
            WorkSessionComputation updatedComputation,
            OffsetDateTime editedAt
    ) {
        List<ManualEditLog> auditLogs = new ArrayList<>();

        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.startTime",
                serializeScalar(workSession.getStartTime()),
                serializeScalar(request.startTime()),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.endTime",
                serializeScalar(workSession.getEndTime()),
                serializeScalar(request.endTime()),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.notes",
                workSession.getNotes(),
                request.notes(),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.workDate",
                serializeScalar(workSession.getWorkDate()),
                serializeScalar(newWorkDate),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.goalMinutes",
                serializeScalar(workSession.getGoalMinutes()),
                serializeScalar(newGoalMinutes),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.workedMinutes",
                serializeScalar(workSession.getWorkedMinutes()),
                serializeScalar(updatedComputation.workedMinutes()),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.breakMinutes",
                serializeScalar(workSession.getBreakMinutes()),
                serializeScalar(updatedComputation.breakMinutes()),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.extraMinutes",
                serializeScalar(workSession.getExtraMinutes()),
                serializeScalar(updatedComputation.extraMinutes()),
                request.reason(), editedAt);
        addAuditLogIfChanged(auditLogs, workSession, appUser, "workSession.status",
                serializeScalar(workSession.getStatus().name()),
                WorkSessionStatus.EDITED.name(),
                request.reason(), editedAt);

        Map<UUID, BreakAuditSnapshot> existingBreaksById = new HashMap<>();
        for (BreakSession existingBreak : existingBreaks) {
            existingBreaksById.put(existingBreak.getId(), new BreakAuditSnapshot(
                    existingBreak.getBreakType().name(),
                    existingBreak.getStartTime(),
                    existingBreak.getEndTime(),
                    existingBreak.getDurationMinutes()
            ));
        }

        int newBreakIndex = 0;
        for (UpdateBreakSessionRequest requestedBreak : request.breaks()) {
            BreakAuditSnapshot newSnapshot = new BreakAuditSnapshot(
                    requestedBreak.breakType().name(),
                    requestedBreak.startTime(),
                    requestedBreak.endTime(),
                    workTimeCalculationService.calculateBreakDurationMinutes(
                            requestedBreak.startTime(),
                            requestedBreak.endTime(),
                            editedAt
                    )
            );

            if (requestedBreak.id() == null) {
                auditLogs.add(ManualEditLog.create(
                        workSession,
                        appUser,
                        "break.new[" + newBreakIndex + "]",
                        null,
                        serializeJson(newSnapshot),
                        request.reason(),
                        editedAt
                ));
                newBreakIndex++;
                continue;
            }

            BreakAuditSnapshot oldSnapshot = existingBreaksById.remove(requestedBreak.id());
            if (oldSnapshot == null) {
                throw new InvalidRequestException("One of the provided breaks does not belong to the work session.");
            }

            addAuditLogIfChanged(
                    auditLogs,
                    workSession,
                    appUser,
                    "break." + requestedBreak.id(),
                    serializeJson(oldSnapshot),
                    serializeJson(newSnapshot),
                    request.reason(),
                    editedAt
            );
        }

        for (Map.Entry<UUID, BreakAuditSnapshot> removedBreak : existingBreaksById.entrySet()) {
            auditLogs.add(ManualEditLog.create(
                    workSession,
                    appUser,
                    "break." + removedBreak.getKey(),
                    serializeJson(removedBreak.getValue()),
                    null,
                    request.reason(),
                    editedAt
            ));
        }

        return auditLogs;
    }

    /**
     * Adds an audit entry when two serialized values differ.
     */
    private void addAuditLogIfChanged(
            List<ManualEditLog> auditLogs,
            WorkSession workSession,
            AppUser appUser,
            String fieldChanged,
            String oldValue,
            String newValue,
            String reason,
            OffsetDateTime editedAt
    ) {
        if (!Objects.equals(oldValue, newValue)) {
            auditLogs.add(ManualEditLog.create(
                    workSession,
                    appUser,
                    fieldChanged,
                    oldValue,
                    newValue,
                    reason,
                    editedAt
            ));
        }
    }

    /**
     * Serializes scalar values in a stable human-readable way.
     */
    private String serializeScalar(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /**
     * Serializes structured values into JSON for audit traces.
     */
    private String serializeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new PersistenceOperationException("The manual edit audit payload could not be serialized.", exception);
        }
    }

    /**
     * Returns the current application timestamp in UTC.
     */
    private OffsetDateTime currentTime() {
        return OffsetDateTime.now(clock);
    }

    /**
     * Derives the business date in Europe/Madrid for a given timestamp.
     */
    private LocalDate toBusinessDate(OffsetDateTime timestamp) {
        return timestamp.atZoneSameInstant(businessZoneId).toLocalDate();
    }

    private record BreakAuditSnapshot(
            String breakType,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            int durationMinutes
    ) {
    }
}
