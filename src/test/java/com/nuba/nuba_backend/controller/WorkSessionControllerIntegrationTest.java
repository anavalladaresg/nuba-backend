package com.nuba.nuba_backend.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuba.nuba_backend.dto.UpdateBreakSessionRequest;
import com.nuba.nuba_backend.dto.UpdateWorkSessionRequest;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.BreakType;
import com.nuba.nuba_backend.entity.CalendarSpecialDay;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.CalendarSpecialDayRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import com.nuba.nuba_backend.service.BreakTimeSpan;
import com.nuba.nuba_backend.service.WorkSessionComputation;
import com.nuba.nuba_backend.service.WorkTimeCalculationService;
import com.nuba.nuba_backend.support.FixedClockTestConfiguration;
import com.nuba.nuba_backend.support.TestJwtDecoderConfiguration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({FixedClockTestConfiguration.class, TestJwtDecoderConfiguration.class})
class WorkSessionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private BreakSessionRepository breakSessionRepository;
    @Autowired
    private ManualEditLogRepository manualEditLogRepository;
    @Autowired
    private WorkSessionRepository workSessionRepository;
    @Autowired
    private UserDailyGoalRepository userDailyGoalRepository;
    @Autowired
    private NotificationSettingsRepository notificationSettingsRepository;
    @Autowired
    private UserWorkSettingsRepository userWorkSettingsRepository;
    @Autowired
    private CalendarSpecialDayRepository calendarSpecialDayRepository;
    @Autowired
    private AppUserRepository appUserRepository;
    @Autowired
    private WorkTimeCalculationService workTimeCalculationService;

    @BeforeEach
    void setUp() {
        breakSessionRepository.deleteAll();
        manualEditLogRepository.deleteAll();
        workSessionRepository.deleteAll();
        calendarSpecialDayRepository.deleteAll();
        userDailyGoalRepository.deleteAll();
        notificationSettingsRepository.deleteAll();
        userWorkSettingsRepository.deleteAll();
        appUserRepository.deleteAll();
    }

    @Test
    void startWorkSessionCreatesAnActiveSession() throws Exception {
        mockMvc.perform(post("/api/work-sessions/start")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workDate").value("2026-03-20"))
                .andExpect(jsonPath("$.targetMinutes").value(480))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void startWorkSessionRejectsSecondActiveSession() throws Exception {
        mockMvc.perform(post("/api/work-sessions/start")
                .with(jwt().jwt(jwt -> jwt
                        .subject("clerk_user_1")
                        .claim("email", "user1@nuba.app"))));

        mockMvc.perform(post("/api/work-sessions/start")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The current user already has an active work session."));
    }

    @Test
    void startWorkSessionUsesZeroTargetForHoliday() throws Exception {
        calendarSpecialDayRepository.save(CalendarSpecialDay.create(
                java.time.LocalDate.of(2026, 3, 20),
                com.nuba.nuba_backend.entity.CalendarSpecialDayType.HOLIDAY,
                "Founders Day",
                null,
                OffsetDateTime.now(ZoneOffset.UTC)
        ));

        mockMvc.perform(post("/api/work-sessions/start")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_2")
                                .claim("email", "user2@nuba.app"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetMinutes").value(0));
    }

    @Test
    void getTodayReturnsCurrentDaySummary() throws Exception {
        mockMvc.perform(post("/api/work-sessions/start")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/work-sessions/today")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.date").value("2026-03-20"))
                .andExpect(jsonPath("$.summary.targetMinutes").value(480))
                .andExpect(jsonPath("$.summary.sessionCount").value(1))
                .andExpect(jsonPath("$.paused").value(false))
                .andExpect(jsonPath("$.activeBreak").doesNotExist())
                .andExpect(jsonPath("$.sessions[0].status").value("ACTIVE"));
    }

    @Test
    void getHistoryReturnsStartedSession() throws Exception {
        mockMvc.perform(post("/api/work-sessions/start")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/work-sessions/history")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].workDate").value("2026-03-20"))
                .andExpect(jsonPath("$.items[0].status").value("ACTIVE"));
    }

    @Test
    void getTodayReturnsActivePauseStateAndProjection() throws Exception {
        mockMvc.perform(post("/api/work-sessions/start")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/work-sessions/pause")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "breakType": "LUNCH"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/work-sessions/today")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paused").value(true))
                .andExpect(jsonPath("$.activeBreak.breakType").value("LUNCH"))
                .andExpect(jsonPath("$.activeBreak.open").value(true))
                .andExpect(jsonPath("$.summary.projectedEndAt").value("2026-03-20T17:00:00Z"))
                .andExpect(jsonPath("$.summary.hasOpenSession").value(true));
    }

    @Test
    void updateWorkSessionRecalculatesSessionAndStoresAuditLogs() throws Exception {
        AppUser appUser = bootstrapUser("clerk_user_1", "user1@nuba.app");
        WorkSession workSession = persistCompletedSession(
                appUser,
                LocalDate.of(2026, 3, 20),
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                OffsetDateTime.parse("2026-03-20T17:00:00Z"),
                480,
                List.of(new BreakBlueprint(
                        BreakType.LUNCH,
                        OffsetDateTime.parse("2026-03-20T12:00:00Z"),
                        OffsetDateTime.parse("2026-03-20T12:30:00Z")
                ))
        );
        BreakSession persistedBreak = breakSessionRepository.findAllByWorkSessionIdOrderByStartTimeAsc(workSession.getId()).get(0);

        UpdateWorkSessionRequest request = new UpdateWorkSessionRequest(
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                OffsetDateTime.parse("2026-03-20T16:00:00Z"),
                "Salida antes por cita",
                "Corregido manualmente tras revisar el fichaje.",
                List.of(new UpdateBreakSessionRequest(
                        persistedBreak.getId(),
                        BreakType.LUNCH,
                        OffsetDateTime.parse("2026-03-20T12:00:00Z"),
                        OffsetDateTime.parse("2026-03-20T12:15:00Z")
                ))
        );

        mockMvc.perform(put("/api/work-sessions/{id}", workSession.getId())
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("EDITED"))
                .andExpect(jsonPath("$.session.workedMinutes").value(465))
                .andExpect(jsonPath("$.session.breakMinutes").value(15))
                .andExpect(jsonPath("$.session.extraMinutes").value(0))
                .andExpect(jsonPath("$.breaks[0].durationMinutes").value(15))
                .andExpect(jsonPath("$.manualEdits[*].fieldChanged", hasItem("workSession.endTime")))
                .andExpect(jsonPath("$.manualEdits[*].fieldChanged", hasItem("workSession.workedMinutes")))
                .andExpect(jsonPath("$.manualEdits[*].fieldChanged", hasItem("workSession.breakMinutes")))
                .andExpect(jsonPath("$.manualEdits[*].fieldChanged", hasItem("workSession.status")))
                .andExpect(jsonPath("$.manualEdits[*].fieldChanged", hasItem("break." + persistedBreak.getId())));

        List<com.nuba.nuba_backend.entity.ManualEditLog> auditLogs =
                manualEditLogRepository.findAllByWorkSessionIdOrderByEditedAtDesc(workSession.getId());

        org.assertj.core.api.Assertions.assertThat(auditLogs)
                .isNotEmpty()
                .allMatch(log -> log.getReason().equals("Corregido manualmente tras revisar el fichaje."));
    }

    @Test
    void getHistoryAppliesDateFiltersAndPagination() throws Exception {
        AppUser appUser = bootstrapUser("clerk_user_1", "user1@nuba.app");
        persistCompletedSession(
                appUser,
                LocalDate.of(2026, 3, 18),
                OffsetDateTime.parse("2026-03-18T08:00:00Z"),
                OffsetDateTime.parse("2026-03-18T16:00:00Z"),
                480,
                List.of()
        );
        persistCompletedSession(
                appUser,
                LocalDate.of(2026, 3, 19),
                OffsetDateTime.parse("2026-03-19T08:00:00Z"),
                OffsetDateTime.parse("2026-03-19T16:00:00Z"),
                480,
                List.of()
        );
        persistCompletedSession(
                appUser,
                LocalDate.of(2026, 3, 20),
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                OffsetDateTime.parse("2026-03-20T16:00:00Z"),
                480,
                List.of()
        );

        mockMvc.perform(get("/api/work-sessions/history")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app"))
                        .param("from", "2026-03-19")
                        .param("to", "2026-03-20")
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.items[0].workDate").value("2026-03-19"));
    }

    @Test
    void getHistoryRejectsInvalidRange() throws Exception {
        bootstrapUser("clerk_user_1", "user1@nuba.app");

        mockMvc.perform(get("/api/work-sessions/history")
                        .with(authenticatedUser("clerk_user_1", "user1@nuba.app"))
                        .param("from", "2026-03-21")
                        .param("to", "2026-03-20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The history range is invalid because 'from' is after 'to'."));
    }

    private JwtRequestPostProcessor authenticatedUser(String clerkUserId, String email) {
        return jwt().jwt(jwt -> jwt.subject(clerkUserId).claim("email", email));
    }

    private AppUser bootstrapUser(String clerkUserId, String email) throws Exception {
        mockMvc.perform(get("/api/me").with(authenticatedUser(clerkUserId, email)))
                .andExpect(status().isOk());

        return appUserRepository.findByClerkUserId(clerkUserId).orElseThrow();
    }

    private WorkSession persistCompletedSession(
            AppUser appUser,
            LocalDate workDate,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            int goalMinutes,
            List<BreakBlueprint> breaks
    ) {
        WorkSession workSession = workSessionRepository.save(WorkSession.start(appUser, workDate, startTime, goalMinutes));
        List<BreakSession> persistedBreaks = breaks.stream()
                .map(breakBlueprint -> {
                    BreakSession breakSession = BreakSession.start(workSession, breakBlueprint.breakType(), breakBlueprint.startTime());
                    breakSession.complete(
                            breakBlueprint.endTime(),
                            workTimeCalculationService.calculateBreakDurationMinutes(
                                    breakBlueprint.startTime(),
                                    breakBlueprint.endTime(),
                                    endTime
                            )
                    );
                    return breakSessionRepository.save(breakSession);
                })
                .toList();

        workSession.complete(endTime);
        WorkSessionComputation computation = workTimeCalculationService.calculateSession(
                startTime,
                endTime,
                workSession.getStatus(),
                goalMinutes,
                persistedBreaks.stream()
                        .map(breakSession -> new BreakTimeSpan(
                                breakSession.getId(),
                                breakSession.getBreakType(),
                                breakSession.getStartTime(),
                                breakSession.getEndTime()
                        ))
                        .toList(),
                false,
                endTime
        );
        workSession.refreshComputedMinutes(
                computation.workedMinutes(),
                computation.breakMinutes(),
                computation.extraMinutes(),
                endTime
        );

        return workSessionRepository.save(workSession);
    }

    private record BreakBlueprint(
            BreakType breakType,
            OffsetDateTime startTime,
            OffsetDateTime endTime
    ) {
    }
}
