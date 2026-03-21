package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.TodayWorkSessionResponse;
import com.nuba.nuba_backend.dto.WorkSessionDetailResponse;
import com.nuba.nuba_backend.dto.WorkSessionHistoryResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.exception.ResourceNotFoundException;
import com.nuba.nuba_backend.mapper.WorkSessionMapper;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles read-only work-session queries for the authenticated user.
 */
@Service
@RequiredArgsConstructor
public class WorkSessionQueryService {

    private final CurrentAppUserService currentAppUserService;
    private final WorkSessionRepository workSessionRepository;
    private final BreakSessionRepository breakSessionRepository;
    private final ManualEditLogRepository manualEditLogRepository;
    private final UserWorkSettingsRepository userWorkSettingsRepository;
    private final WorkSessionProjectionService workSessionProjectionService;
    private final WorkSessionMapper workSessionMapper;
    private final Clock clock;
    private final ZoneId businessZoneId;

    /**
     * Returns the aggregated view of the current business date.
     */
    @Transactional(readOnly = true)
    public TodayWorkSessionResponse getToday() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = currentTime();
        LocalDate today = toBusinessDate(now);

        List<WorkSession> daySessions = workSessionRepository.findAllByUserIdAndWorkDateOrderByStartTimeAsc(
                appUser.getId(),
                today
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(daySessions);
        WorkSession openSession = daySessions.stream()
                .filter(WorkSession::isOpen)
                .findFirst()
                .orElse(null);
        BreakSession activeBreak = openSession == null || !openSession.isPaused()
                ? null
                : breaksBySessionId.getOrDefault(openSession.getId(), List.of()).stream()
                        .filter(BreakSession::isOpen)
                        .findFirst()
                        .orElse(null);

        return new TodayWorkSessionResponse(
                workSessionProjectionService.buildDaySummary(
                        appUser,
                        today,
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                ),
                openSession != null && openSession.isPaused(),
                activeBreak == null ? null : workSessionProjectionService.toBreakResponse(activeBreak, now),
                workSessionProjectionService.toSessionResponses(
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                ),
                workSessionProjectionService.buildTimeline(daySessions, breaksBySessionId)
        );
    }

    /**
     * Returns paginated work-session history filtered optionally by a date range.
     */
    @Transactional(readOnly = true)
    public WorkSessionHistoryResponse getHistory(LocalDate fromDate, LocalDate toDate, int page, int size) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new InvalidRequestException("The history range is invalid because 'from' is after 'to'.");
        }

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = currentTime();

        Page<WorkSession> sessionsPage = workSessionRepository.findHistoryByUserId(
                appUser.getId(),
                fromDate,
                toDate,
                PageRequest.of(page, size)
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(sessionsPage.getContent());

        return new WorkSessionHistoryResponse(
                fromDate,
                toDate,
                sessionsPage.getNumber(),
                sessionsPage.getSize(),
                sessionsPage.getTotalElements(),
                sessionsPage.getTotalPages(),
                workSessionProjectionService.toSessionResponses(
                        sessionsPage.getContent(),
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                )
        );
    }

    /**
     * Returns the full detail of a work session that belongs to the authenticated user.
     */
    @Transactional(readOnly = true)
    public WorkSessionDetailResponse getWorkSession(UUID workSessionId) {
        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = currentTime();

        WorkSession workSession = workSessionRepository.findByIdAndUserId(workSessionId, appUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("The requested work session does not exist."));

        List<BreakSession> sessionBreaks = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSessionId);
        List<WorkSession> daySessions = workSessionRepository.findAllByUserIdAndWorkDateOrderByStartTimeAsc(
                appUser.getId(),
                workSession.getWorkDate()
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(daySessions);
        WorkSessionResponse sessionResponse = workSessionProjectionService.toSessionResponses(
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                ).stream()
                .filter(response -> response.id().equals(workSessionId))
                .findFirst()
                .orElseThrow(() -> new PersistenceOperationException(
                        "The requested work session could not be projected."
                ));

        return new WorkSessionDetailResponse(
                sessionResponse,
                workSessionProjectionService.buildDaySummary(
                        appUser,
                        workSession.getWorkDate(),
                        daySessions,
                        breaksBySessionId,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                ),
                workSessionProjectionService.toBreakResponses(sessionBreaks, now),
                workSessionProjectionService.buildTimeline(daySessions, breaksBySessionId),
                manualEditLogRepository.findAllByWorkSessionIdOrderByEditedAtDesc(workSessionId).stream()
                        .map(workSessionMapper::toResponse)
                        .toList()
        );
    }

    private UserWorkSettings getRequiredWorkSettings(UUID userId) {
        return userWorkSettingsRepository.findByUserId(userId)
                .orElseThrow(() -> new PersistenceOperationException("The current user does not have work settings."));
    }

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

    private OffsetDateTime currentTime() {
        return OffsetDateTime.now(clock);
    }

    private LocalDate toBusinessDate(OffsetDateTime timestamp) {
        return timestamp.atZoneSameInstant(businessZoneId).toLocalDate();
    }
}
