package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.CalendarDayResponse;
import com.nuba.nuba_backend.dto.CalendarMonthResponse;
import com.nuba.nuba_backend.dto.DailyWorkSummaryResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Produces month-calendar aggregates for the authenticated user.
 */
@Service
@RequiredArgsConstructor
public class CalendarService {

    private final CurrentAppUserService currentAppUserService;
    private final UserWorkSettingsRepository userWorkSettingsRepository;
    private final WorkSessionRepository workSessionRepository;
    private final BreakSessionRepository breakSessionRepository;
    private final WorkSessionProjectionService workSessionProjectionService;
    private final Clock clock;

    /**
     * Returns day-level aggregates for the requested month.
     */
    @Transactional(readOnly = true)
    public CalendarMonthResponse getMonth(int year, int month) {
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.of(year, month);
        } catch (DateTimeException exception) {
            throw new InvalidRequestException("The requested calendar month is not valid.");
        }

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);

        LocalDate fromDate = yearMonth.atDay(1);
        LocalDate toDate = yearMonth.atEndOfMonth();
        List<WorkSession> workSessions = workSessionRepository.findAllByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(
                appUser.getId(),
                fromDate,
                toDate
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(workSessions);
        Map<LocalDate, DailyWorkSummaryResponse> summariesByDate = workSessionProjectionService.buildDaySummaries(
                appUser,
                fromDate,
                toDate,
                workSessions,
                breaksBySessionId,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );

        Map<LocalDate, String> latestStatusByDate = new HashMap<>();
        for (WorkSession workSession : workSessions) {
            latestStatusByDate.put(workSession.getWorkDate(), workSession.getStatus().name());
        }

        List<CalendarDayResponse> days = summariesByDate.values().stream()
                .map(summary -> workSessionProjectionService.toCalendarDayResponse(
                        summary,
                        latestStatusByDate.get(summary.date())
                ))
                .toList();

        return new CalendarMonthResponse(yearMonth.getYear(), yearMonth.getMonthValue(), days);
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
}
