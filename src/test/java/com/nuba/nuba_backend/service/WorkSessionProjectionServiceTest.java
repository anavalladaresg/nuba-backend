package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.nuba.nuba_backend.dto.DailyWorkSummaryResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkSessionProjectionServiceTest {

    @Mock
    private WorkTargetService workTargetService;

    private WorkSessionProjectionService workSessionProjectionService;
    private AppUser appUser;

    @BeforeEach
    void setUp() {
        workSessionProjectionService = new WorkSessionProjectionService(
                new WorkTimeCalculationService(),
                workTargetService,
                new com.nuba.nuba_backend.mapper.WorkSessionMapper()
        );
        appUser = AppUser.create(
                new AuthenticatedUser("clerk_user_1", "user1@nuba.app", "Ana"),
                "Europe/Madrid",
                OffsetDateTime.parse("2026-03-20T07:00:00Z")
        );
    }

    @Test
    void buildDaySummaryUsesAccumulatedWorkedMinutesAcrossMultipleSessionsForProjection() {
        LocalDate workDate = LocalDate.of(2026, 3, 20);
        when(workTargetService.resolveTarget(appUser, workDate))
                .thenReturn(new WorkTargetSnapshot(workDate, 480, false, false, null));

        WorkSession morningSession = WorkSession.start(
                appUser,
                workDate,
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                480
        );
        morningSession.complete(OffsetDateTime.parse("2026-03-20T12:00:00Z"));

        WorkSession afternoonSession = WorkSession.start(
                appUser,
                workDate,
                OffsetDateTime.parse("2026-03-20T13:00:00Z"),
                480
        );

        DailyWorkSummaryResponse summary = workSessionProjectionService.buildDaySummary(
                appUser,
                workDate,
                List.of(morningSession, afternoonSession),
                new java.util.HashMap<>(),
                false,
                OffsetDateTime.parse("2026-03-20T15:00:00Z")
        );

        assertThat(summary.workedMinutes()).isEqualTo(360);
        assertThat(summary.remainingMinutes()).isEqualTo(120);
        assertThat(summary.projectedEndAt()).isEqualTo(OffsetDateTime.parse("2026-03-20T17:00:00Z"));
        assertThat(summary.hasOpenSession()).isTrue();
    }

    @Test
    void buildDaySummaryCalculatesExtraMinutesFromTheWholeDayInsteadOfPerSession() {
        LocalDate workDate = LocalDate.of(2026, 3, 20);
        when(workTargetService.resolveTarget(appUser, workDate))
                .thenReturn(new WorkTargetSnapshot(workDate, 480, false, false, null));

        WorkSession firstSession = WorkSession.start(
                appUser,
                workDate,
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                480
        );
        firstSession.complete(OffsetDateTime.parse("2026-03-20T13:00:00Z"));

        WorkSession secondSession = WorkSession.start(
                appUser,
                workDate,
                OffsetDateTime.parse("2026-03-20T14:00:00Z"),
                480
        );
        secondSession.complete(OffsetDateTime.parse("2026-03-20T18:00:00Z"));

        DailyWorkSummaryResponse summary = workSessionProjectionService.buildDaySummary(
                appUser,
                workDate,
                List.of(firstSession, secondSession),
                new java.util.HashMap<>(),
                false,
                OffsetDateTime.parse("2026-03-20T18:00:00Z")
        );

        assertThat(summary.workedMinutes()).isEqualTo(540);
        assertThat(summary.extraMinutes()).isEqualTo(60);
        assertThat(summary.remainingMinutes()).isZero();
        assertThat(summary.projectedEndAt()).isNull();
    }
}
