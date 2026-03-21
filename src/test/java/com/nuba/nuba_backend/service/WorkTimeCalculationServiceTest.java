package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nuba.nuba_backend.entity.BreakType;
import com.nuba.nuba_backend.entity.WorkSessionStatus;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorkTimeCalculationServiceTest {

    private final WorkTimeCalculationService workTimeCalculationService = new WorkTimeCalculationService();

    @Test
    void calculateSessionExcludesBreakMinutesFromWorkedTime() {
        WorkSessionComputation computation = workTimeCalculationService.calculateSession(
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                OffsetDateTime.parse("2026-03-20T17:00:00Z"),
                WorkSessionStatus.COMPLETED,
                480,
                List.of(new BreakTimeSpan(
                        UUID.randomUUID(),
                        BreakType.LUNCH,
                        OffsetDateTime.parse("2026-03-20T12:00:00Z"),
                        OffsetDateTime.parse("2026-03-20T12:30:00Z")
                )),
                false,
                OffsetDateTime.parse("2026-03-20T17:00:00Z")
        );

        assertThat(computation.workedMinutes()).isEqualTo(510);
        assertThat(computation.breakMinutes()).isEqualTo(30);
        assertThat(computation.extraMinutes()).isEqualTo(30);
        assertThat(computation.remainingMinutes()).isZero();
        assertThat(computation.projectedEndTime()).isEqualTo(OffsetDateTime.parse("2026-03-20T17:00:00Z"));
    }

    @Test
    void calculatePausedSessionProjectsExitAssumingResumeNow() {
        WorkSessionComputation computation = workTimeCalculationService.calculateSession(
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                null,
                WorkSessionStatus.PAUSED,
                480,
                List.of(
                        new BreakTimeSpan(
                                UUID.randomUUID(),
                                BreakType.OTHER,
                                OffsetDateTime.parse("2026-03-20T10:00:00Z"),
                                OffsetDateTime.parse("2026-03-20T10:10:00Z")
                        ),
                        new BreakTimeSpan(
                                UUID.randomUUID(),
                                BreakType.LUNCH,
                                OffsetDateTime.parse("2026-03-20T12:00:00Z"),
                                null
                        )
                ),
                false,
                OffsetDateTime.parse("2026-03-20T13:00:00Z")
        );

        assertThat(computation.workedMinutes()).isEqualTo(230);
        assertThat(computation.breakMinutes()).isEqualTo(70);
        assertThat(computation.extraMinutes()).isZero();
        assertThat(computation.remainingMinutes()).isEqualTo(250);
        assertThat(computation.projectedEndTime()).isEqualTo(OffsetDateTime.parse("2026-03-20T17:10:00Z"));
    }

    @Test
    void calculateSessionRejectsOverlappingBreaks() {
        assertThatThrownBy(() -> workTimeCalculationService.calculateSession(
                OffsetDateTime.parse("2026-03-20T08:00:00Z"),
                OffsetDateTime.parse("2026-03-20T17:00:00Z"),
                WorkSessionStatus.COMPLETED,
                480,
                List.of(
                        new BreakTimeSpan(
                                UUID.randomUUID(),
                                BreakType.OTHER,
                                OffsetDateTime.parse("2026-03-20T12:00:00Z"),
                                OffsetDateTime.parse("2026-03-20T12:20:00Z")
                        ),
                        new BreakTimeSpan(
                                UUID.randomUUID(),
                                BreakType.LUNCH,
                                OffsetDateTime.parse("2026-03-20T12:10:00Z"),
                                OffsetDateTime.parse("2026-03-20T12:30:00Z")
                        )
                ),
                false,
                OffsetDateTime.parse("2026-03-20T17:00:00Z")
        ))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Breaks cannot overlap each other.");
    }
}
