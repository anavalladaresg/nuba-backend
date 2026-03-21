package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.BreakSessionResponse;
import com.nuba.nuba_backend.dto.CalendarDayResponse;
import com.nuba.nuba_backend.dto.DailyWorkSummaryResponse;
import com.nuba.nuba_backend.dto.StatisticsSummaryResponse;
import com.nuba.nuba_backend.dto.WorkTimelineEventResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.mapper.WorkSessionMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Builds reusable work-session and day-level read models from persisted session timelines.
 */
@Service
@RequiredArgsConstructor
public class WorkSessionProjectionService {

    private final WorkTimeCalculationService workTimeCalculationService;
    private final WorkTargetService workTargetService;
    private final WorkSessionMapper workSessionMapper;

    /**
     * Recalculates a single work session and maps it into the API response.
     */
    public WorkSessionResponse toSessionResponse(
            WorkSession workSession,
            List<BreakSession> breaks,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        return workSessionMapper.toResponse(
                workSession,
                calculateSession(workSession, breaks, lunchCountsAsWorkTime, referenceTime)
        );
    }

    /**
     * Recalculates a list of sessions and maps them into API responses.
     */
    public List<WorkSessionResponse> toSessionResponses(
            List<WorkSession> workSessions,
            Map<UUID, List<BreakSession>> breaksBySessionId,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        Map<UUID, WorkSessionResponse> responsesBySessionId = new java.util.HashMap<>();
        Map<LocalDate, List<WorkSession>> sessionsByDate = workSessions.stream()
                .collect(
                        LinkedHashMap::new,
                        (grouped, workSession) -> grouped
                                .computeIfAbsent(workSession.getWorkDate(), ignored -> new ArrayList<>())
                                .add(workSession),
                        LinkedHashMap::putAll
                );

        for (List<WorkSession> daySessions : sessionsByDate.values()) {
            int cumulativeWorkedMinutes = 0;

            for (WorkSession workSession : daySessions.stream()
                    .sorted(Comparator.comparing(WorkSession::getStartTime))
                    .toList()) {
                WorkSessionComputation computation = calculateSession(
                        workSession,
                        breaksBySessionId.getOrDefault(workSession.getId(), List.of()),
                        lunchCountsAsWorkTime,
                        referenceTime
                );

                cumulativeWorkedMinutes += computation.workedMinutes();
                int accumulatedExtraMinutes = Math.max(0, cumulativeWorkedMinutes - workSession.getGoalMinutes());
                OffsetDateTime projectedEndTime = computation.projectedEndTime();

                if (workSession.isOpen()) {
                    int remainingMinutes = Math.max(0, workSession.getGoalMinutes() - cumulativeWorkedMinutes);
                    projectedEndTime = referenceTime.plusMinutes(remainingMinutes);
                }

                responsesBySessionId.put(
                        workSession.getId(),
                        workSessionMapper.toResponse(
                                workSession,
                                computation.workedMinutes(),
                                computation.breakMinutes(),
                                accumulatedExtraMinutes,
                                projectedEndTime
                        )
                );
            }
        }

        return workSessions.stream()
                .map(workSession -> responsesBySessionId.get(workSession.getId()))
                .toList();
    }

    /**
     * Maps persisted breaks into API responses, calculating open durations on the fly when needed.
     */
    public List<BreakSessionResponse> toBreakResponses(List<BreakSession> breaks, OffsetDateTime referenceTime) {
        return breaks.stream()
                .map(breakSession -> toBreakResponse(breakSession, referenceTime))
                .toList();
    }

    /**
     * Maps a single persisted break into the API response, calculating open duration on the fly when needed.
     */
    public BreakSessionResponse toBreakResponse(BreakSession breakSession, OffsetDateTime referenceTime) {
        return workSessionMapper.toResponse(
                breakSession,
                workTimeCalculationService.calculateBreakDurationMinutes(
                        breakSession.getStartTime(),
                        breakSession.getEndTime(),
                        referenceTime
                )
        );
    }

    /**
     * Calculates the current derived state of a persisted work session.
     */
    public WorkSessionComputation calculateSession(
            WorkSession workSession,
            List<BreakSession> breaks,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        List<BreakTimeSpan> breakTimeSpans = breaks.stream()
                .map(breakSession -> new BreakTimeSpan(
                        breakSession.getId(),
                        breakSession.getBreakType(),
                        breakSession.getStartTime(),
                        breakSession.getEndTime()
                ))
                .toList();

        return workTimeCalculationService.calculateSession(
                workSession.getStartTime(),
                workSession.getEndTime(),
                workSession.getStatus(),
                workSession.getGoalMinutes(),
                breakTimeSpans,
                lunchCountsAsWorkTime,
                referenceTime
        );
    }

    /**
     * Aggregates the full state of a single business date.
     */
    public DailyWorkSummaryResponse buildDaySummary(
            AppUser appUser,
            LocalDate date,
            List<WorkSession> daySessions,
            Map<UUID, List<BreakSession>> breaksBySessionId,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        WorkTargetSnapshot targetSnapshot = workTargetService.resolveTarget(appUser, date);
        DayAggregate dayAggregate = aggregateDay(
                targetSnapshot.targetMinutes(),
                daySessions,
                breaksBySessionId,
                lunchCountsAsWorkTime,
                referenceTime
        );

        return new DailyWorkSummaryResponse(
                date,
                targetSnapshot.targetMinutes(),
                dayAggregate.workedMinutes(),
                dayAggregate.breakMinutes(),
                dayAggregate.extraMinutes(),
                dayAggregate.remainingMinutes(),
                dayAggregate.projectedEndTime(),
                targetSnapshot.weekend(),
                targetSnapshot.holiday(),
                targetSnapshot.specialDayName(),
                daySessions.size(),
                dayAggregate.hasOpenSession()
        );
    }

    /**
     * Aggregates a full inclusive date range into day-level summaries.
     */
    public Map<LocalDate, DailyWorkSummaryResponse> buildDaySummaries(
            AppUser appUser,
            LocalDate fromDate,
            LocalDate toDate,
            List<WorkSession> workSessions,
            Map<UUID, List<BreakSession>> breaksBySessionId,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        Map<LocalDate, List<WorkSession>> sessionsByDate = workSessions.stream()
                .collect(
                        LinkedHashMap::new,
                        (grouped, workSession) -> grouped
                                .computeIfAbsent(workSession.getWorkDate(), ignored -> new ArrayList<>())
                                .add(workSession),
                        LinkedHashMap::putAll
                );

        Map<LocalDate, WorkTargetSnapshot> targetsByDate = workTargetService.resolveTargets(appUser, fromDate, toDate);
        Map<LocalDate, DailyWorkSummaryResponse> summaries = new LinkedHashMap<>();

        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            WorkTargetSnapshot targetSnapshot = targetsByDate.get(cursor);
            List<WorkSession> daySessions = sessionsByDate.getOrDefault(cursor, List.of());
            DayAggregate dayAggregate = aggregateDay(
                    targetSnapshot.targetMinutes(),
                    daySessions,
                    breaksBySessionId,
                    lunchCountsAsWorkTime,
                    referenceTime
            );

            summaries.put(cursor, new DailyWorkSummaryResponse(
                    cursor,
                    targetSnapshot.targetMinutes(),
                    dayAggregate.workedMinutes(),
                    dayAggregate.breakMinutes(),
                    dayAggregate.extraMinutes(),
                    dayAggregate.remainingMinutes(),
                    dayAggregate.projectedEndTime(),
                    targetSnapshot.weekend(),
                    targetSnapshot.holiday(),
                    targetSnapshot.specialDayName(),
                    daySessions.size(),
                    dayAggregate.hasOpenSession()
            ));

            cursor = cursor.plusDays(1);
        }

        return summaries;
    }

    /**
     * Converts a day summary into the month-calendar representation.
     */
    public CalendarDayResponse toCalendarDayResponse(DailyWorkSummaryResponse summary, String latestStatus) {
        return new CalendarDayResponse(
                summary.date(),
                summary.targetMinutes(),
                summary.workedMinutes(),
                summary.breakMinutes(),
                summary.extraMinutes(),
                summary.remainingMinutes(),
                summary.weekend(),
                summary.holiday(),
                summary.specialDayName(),
                summary.sessionCount(),
                summary.hasOpenSession(),
                latestStatus
        );
    }

    /**
     * Produces aggregate statistics for a date range from already built day-level responses.
     */
    public StatisticsSummaryResponse buildStatisticsSummary(
            LocalDate fromDate,
            LocalDate toDate,
            List<CalendarDayResponse> days
    ) {
        int targetMinutes = days.stream().mapToInt(CalendarDayResponse::targetMinutes).sum();
        int workedMinutes = days.stream().mapToInt(CalendarDayResponse::workedMinutes).sum();
        int breakMinutes = days.stream().mapToInt(CalendarDayResponse::breakMinutes).sum();
        int extraMinutes = days.stream().mapToInt(CalendarDayResponse::extraMinutes).sum();
        int totalSessions = days.stream().mapToInt(CalendarDayResponse::sessionCount).sum();
        int workedDays = (int) days.stream().filter(day -> day.workedMinutes() > 0).count();
        double completionRate = targetMinutes == 0
                ? 0.0
                : BigDecimal.valueOf((workedMinutes * 100.0d) / targetMinutes)
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

        return new StatisticsSummaryResponse(
                fromDate,
                toDate,
                targetMinutes,
                workedMinutes,
                breakMinutes,
                extraMinutes,
                Math.max(0, targetMinutes - workedMinutes),
                totalSessions,
                workedDays,
                completionRate
        );
    }

    /**
     * Produces the ordered full-day timeline across sessions and breaks.
     */
    public List<WorkTimelineEventResponse> buildTimeline(
            List<WorkSession> daySessions,
            Map<UUID, List<BreakSession>> breaksBySessionId
    ) {
        List<TimelineEvent> events = new ArrayList<>();

        for (WorkSession daySession : daySessions) {
            events.add(new TimelineEvent(daySession.getId(), null, "SESSION_STARTED", daySession.getStartTime(), 0));
            for (BreakSession breakSession : breaksBySessionId.getOrDefault(daySession.getId(), List.of())) {
                events.add(new TimelineEvent(
                        daySession.getId(),
                        breakSession.getId(),
                        "BREAK_STARTED",
                        breakSession.getStartTime(),
                        1
                ));
                if (breakSession.getEndTime() != null) {
                    events.add(new TimelineEvent(
                            daySession.getId(),
                            breakSession.getId(),
                            "BREAK_ENDED",
                            breakSession.getEndTime(),
                            2
                    ));
                }
            }

            if (daySession.getEndTime() != null) {
                events.add(new TimelineEvent(daySession.getId(), null, "SESSION_STOPPED", daySession.getEndTime(), 3));
            }
        }

        return events.stream()
                .sorted(Comparator
                        .comparing(TimelineEvent::occurredAt)
                        .thenComparingInt(TimelineEvent::sortOrder))
                .map(event -> workSessionMapper.toTimelineEvent(
                        event.workSessionId(),
                        event.breakSessionId(),
                        event.type(),
                        event.occurredAt()
                ))
                .toList();
    }

    private record TimelineEvent(
            UUID workSessionId,
            UUID breakSessionId,
            String type,
            OffsetDateTime occurredAt,
            int sortOrder
    ) {
    }

    private DayAggregate aggregateDay(
            int targetMinutes,
            List<WorkSession> daySessions,
            Map<UUID, List<BreakSession>> breaksBySessionId,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        int workedMinutes = 0;
        int breakMinutes = 0;
        boolean hasOpenSession = false;

        for (WorkSession daySession : daySessions) {
            WorkSessionComputation computation = calculateSession(
                    daySession,
                    breaksBySessionId.getOrDefault(daySession.getId(), List.of()),
                    lunchCountsAsWorkTime,
                    referenceTime
            );
            workedMinutes += computation.workedMinutes();
            breakMinutes += computation.breakMinutes();
            hasOpenSession = hasOpenSession || daySession.isOpen();
        }

        int extraMinutes = Math.max(0, workedMinutes - targetMinutes);
        int remainingMinutes = Math.max(0, targetMinutes - workedMinutes);
        OffsetDateTime projectedEndTime = hasOpenSession ? referenceTime.plusMinutes(remainingMinutes) : null;

        return new DayAggregate(
                workedMinutes,
                breakMinutes,
                extraMinutes,
                remainingMinutes,
                projectedEndTime,
                hasOpenSession
        );
    }

    private record DayAggregate(
            int workedMinutes,
            int breakMinutes,
            int extraMinutes,
            int remainingMinutes,
            OffsetDateTime projectedEndTime,
            boolean hasOpenSession
    ) {
    }
}
