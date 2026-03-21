package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.CalendarDayResponse;
import com.nuba.nuba_backend.dto.DashboardStatisticsResponse;
import com.nuba.nuba_backend.dto.DailyWorkSummaryResponse;
import com.nuba.nuba_backend.dto.MonthlyStatisticsResponse;
import com.nuba.nuba_backend.dto.StatisticsSummaryResponse;
import com.nuba.nuba_backend.dto.WeeklyStatisticsResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.entity.WorkSessionStatus;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Produces weekly, monthly and dashboard statistics for the authenticated user.
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private static final EnumSet<WorkSessionStatus> OPEN_STATUSES =
            EnumSet.of(WorkSessionStatus.ACTIVE, WorkSessionStatus.PAUSED);

    private final CurrentAppUserService currentAppUserService;
    private final UserWorkSettingsRepository userWorkSettingsRepository;
    private final WorkSessionRepository workSessionRepository;
    private final BreakSessionRepository breakSessionRepository;
    private final WorkSessionProjectionService workSessionProjectionService;
    private final Clock clock;
    private final ZoneId businessZoneId;

    /**
     * Returns aggregates for the requested week.
     */
    @Transactional(readOnly = true)
    public WeeklyStatisticsResponse getWeekly(LocalDate weekStart) {
        LocalDate resolvedWeekStart = resolveWeekStart(weekStart);
        LocalDate weekEnd = resolvedWeekStart.plusDays(6);

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);

        List<CalendarDayResponse> days = buildCalendarDaysForRange(
                appUser,
                userWorkSettings,
                resolvedWeekStart,
                weekEnd,
                now
        );

        return new WeeklyStatisticsResponse(
                resolvedWeekStart,
                weekEnd,
                workSessionProjectionService.buildStatisticsSummary(resolvedWeekStart, weekEnd, days),
                days
        );
    }

    /**
     * Returns aggregates for the requested month.
     */
    @Transactional(readOnly = true)
    public MonthlyStatisticsResponse getMonthly(Integer year, Integer month) {
        YearMonth yearMonth = resolveYearMonth(year, month);

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);

        LocalDate fromDate = yearMonth.atDay(1);
        LocalDate toDate = yearMonth.atEndOfMonth();
        List<CalendarDayResponse> days = buildCalendarDaysForRange(
                appUser,
                userWorkSettings,
                fromDate,
                toDate,
                now
        );

        return new MonthlyStatisticsResponse(
                yearMonth.getYear(),
                yearMonth.getMonthValue(),
                workSessionProjectionService.buildStatisticsSummary(fromDate, toDate, days),
                days
        );
    }

    /**
     * Returns a compact dashboard payload with today, current week and current month.
     */
    @Transactional(readOnly = true)
    public DashboardStatisticsResponse getDashboard() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate today = now.atZoneSameInstant(businessZoneId).toLocalDate();

        List<WorkSession> todaySessions = workSessionRepository.findAllByUserIdAndWorkDateOrderByStartTimeAsc(
                appUser.getId(),
                today
        );
        Map<UUID, List<BreakSession>> todayBreaks = loadBreaksBySessionId(todaySessions);
        DailyWorkSummaryResponse todaySummary = workSessionProjectionService.buildDaySummary(
                appUser,
                today,
                todaySessions,
                todayBreaks,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        List<CalendarDayResponse> weekDays = buildCalendarDaysForRange(appUser, userWorkSettings, weekStart, weekEnd, now);
        StatisticsSummaryResponse weekSummary = workSessionProjectionService.buildStatisticsSummary(weekStart, weekEnd, weekDays);

        YearMonth currentMonth = YearMonth.from(today);
        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate monthEnd = currentMonth.atEndOfMonth();
        List<CalendarDayResponse> monthDays = buildCalendarDaysForRange(appUser, userWorkSettings, monthStart, monthEnd, now);
        StatisticsSummaryResponse monthSummary = workSessionProjectionService.buildStatisticsSummary(monthStart, monthEnd, monthDays);

        WorkSessionResponse openSession = workSessionProjectionService.toSessionResponses(
                        todaySessions,
                        todayBreaks,
                        userWorkSettings.isLunchCountsAsWorkTime(),
                        now
                ).stream()
                .filter(WorkSessionResponse::active)
                .findFirst()
                .orElse(null);

        return new DashboardStatisticsResponse(todaySummary, weekSummary, monthSummary, openSession);
    }

    private List<CalendarDayResponse> buildCalendarDaysForRange(
            AppUser appUser,
            UserWorkSettings userWorkSettings,
            LocalDate fromDate,
            LocalDate toDate,
            OffsetDateTime now
    ) {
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

        return summariesByDate.values().stream()
                .map(summary -> workSessionProjectionService.toCalendarDayResponse(
                        summary,
                        latestStatusByDate.get(summary.date())
                ))
                .toList();
    }

    private LocalDate resolveWeekStart(LocalDate requestedWeekStart) {
        if (requestedWeekStart == null) {
            LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(businessZoneId).toLocalDate();
            return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }

        if (requestedWeekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new InvalidRequestException("The weekly statistics endpoint requires a Monday as weekStart.");
        }

        return requestedWeekStart;
    }

    private YearMonth resolveYearMonth(Integer year, Integer month) {
        if (year == null && month == null) {
            LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(businessZoneId).toLocalDate();
            return YearMonth.from(today);
        }

        if (year == null || month == null) {
            throw new InvalidRequestException("Both year and month are required when requesting a specific month.");
        }

        try {
            return YearMonth.of(year, month);
        } catch (DateTimeException exception) {
            throw new InvalidRequestException("The requested statistics month is not valid.");
        }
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
