package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.CalendarDayResponse;
import com.nuba.nuba_backend.dto.DailyWorkSummaryResponse;
import com.nuba.nuba_backend.dto.StatisticsSummaryResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Produces CSV and PDF exports for the authenticated user's work sessions.
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CurrentAppUserService currentAppUserService;
    private final UserWorkSettingsRepository userWorkSettingsRepository;
    private final WorkSessionRepository workSessionRepository;
    private final BreakSessionRepository breakSessionRepository;
    private final WorkSessionProjectionService workSessionProjectionService;
    private final SimplePdfReportBuilder simplePdfReportBuilder;
    private final Clock clock;
    private final ZoneId businessZoneId;

    /**
     * Exports the selected range as CSV.
     */
    @Transactional(readOnly = true)
    public byte[] exportCsv(LocalDate fromDate, LocalDate toDate) {
        ExportDataset dataset = loadDataset(fromDate, toDate);
        StringBuilder csv = new StringBuilder();
        csv.append("workDate,sessionId,status,startedAt,endedAt,targetMinutes,workedMinutes,breakMinutes,extraMinutes,projectedEndAt,notes\n");

        for (WorkSessionResponse session : dataset.sessions()) {
            csv.append(escapeCsv(session.workDate())).append(',')
                    .append(escapeCsv(session.id())).append(',')
                    .append(escapeCsv(session.status())).append(',')
                    .append(escapeCsv(formatDateTime(session.startedAt()))).append(',')
                    .append(escapeCsv(formatDateTime(session.endedAt()))).append(',')
                    .append(session.targetMinutes()).append(',')
                    .append(session.workedMinutes()).append(',')
                    .append(session.breakMinutes()).append(',')
                    .append(session.extraMinutes()).append(',')
                    .append(escapeCsv(formatDateTime(session.projectedEndAt()))).append(',')
                    .append(escapeCsv(session.notes()))
                    .append('\n');
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Exports the selected range as a lightweight PDF report.
     */
    @Transactional(readOnly = true)
    public byte[] exportPdf(LocalDate fromDate, LocalDate toDate) {
        ExportDataset dataset = loadDataset(fromDate, toDate);

        List<String> lines = new ArrayList<>();
        lines.add("Nuba Work Sessions Report");
        lines.add("Period: " + fromDate + " to " + toDate);
        lines.add("Target: " + dataset.totals().targetMinutes()
                + " min | Worked: " + dataset.totals().workedMinutes()
                + " min | Break: " + dataset.totals().breakMinutes()
                + " min | Extra: " + dataset.totals().extraMinutes() + " min");
        lines.add("Completion: " + dataset.totals().completionRate() + "%");
        lines.add(" ");

        if (dataset.sessions().isEmpty()) {
            lines.add("No work sessions were found for the selected range.");
        } else {
            lines.add("Date | Start | End | Status | Worked | Break | Extra");
            for (WorkSessionResponse session : dataset.sessions()) {
                lines.add(session.workDate()
                        + " | " + formatTime(session.startedAt())
                        + " | " + formatTime(session.endedAt())
                        + " | " + session.status()
                        + " | " + session.workedMinutes()
                        + " | " + session.breakMinutes()
                        + " | " + session.extraMinutes());
            }
        }

        return simplePdfReportBuilder.buildDocument(lines);
    }

    private ExportDataset loadDataset(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new InvalidRequestException("Both 'from' and 'to' query parameters are required for exports.");
        }
        if (fromDate.isAfter(toDate)) {
            throw new InvalidRequestException("The export range is invalid because 'from' is after 'to'.");
        }

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);

        List<WorkSession> workSessions = workSessionRepository.findAllByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(
                appUser.getId(),
                fromDate,
                toDate
        );
        Map<UUID, List<BreakSession>> breaksBySessionId = loadBreaksBySessionId(workSessions);
        List<WorkSessionResponse> sessions = workSessionProjectionService.toSessionResponses(
                workSessions,
                breaksBySessionId,
                userWorkSettings.isLunchCountsAsWorkTime(),
                now
        );

        Map<LocalDate, DailyWorkSummaryResponse> daySummaries = workSessionProjectionService.buildDaySummaries(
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
        List<CalendarDayResponse> days = daySummaries.values().stream()
                .map(summary -> workSessionProjectionService.toCalendarDayResponse(
                        summary,
                        latestStatusByDate.get(summary.date())
                ))
                .toList();

        return new ExportDataset(
                sessions,
                workSessionProjectionService.buildStatisticsSummary(fromDate, toDate, days)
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

    private String formatDateTime(OffsetDateTime dateTime) {
        return dateTime == null ? null : DATE_TIME_FORMATTER.format(dateTime.atZoneSameInstant(businessZoneId));
    }

    private String formatTime(OffsetDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.atZoneSameInstant(businessZoneId).toLocalTime().toString();
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }

    private record ExportDataset(
            List<WorkSessionResponse> sessions,
            StatisticsSummaryResponse totals
    ) {
    }
}
