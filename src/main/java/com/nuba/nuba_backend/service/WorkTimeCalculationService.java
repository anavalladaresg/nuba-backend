package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.entity.BreakType;
import com.nuba.nuba_backend.entity.WorkSessionStatus;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Central service that validates session timelines and recalculates all derived minute counters.
 */
@Service
public class WorkTimeCalculationService {

    /**
     * Validates the supplied timeline and recalculates all derived values for a work session.
     */
    public WorkSessionComputation calculateSession(
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            WorkSessionStatus status,
            int targetMinutes,
            List<BreakTimeSpan> breaks,
            boolean lunchCountsAsWorkTime,
            OffsetDateTime referenceTime
    ) {
        validateTimeline(startTime, endTime, status, breaks, referenceTime);

        OffsetDateTime effectiveEnd = endTime != null ? endTime : referenceTime;
        int sessionMinutes = safeMinutesBetween(startTime, effectiveEnd);
        int breakMinutes = 0;
        int nonWorkingBreakMinutes = 0;

        for (BreakTimeSpan breakTimeSpan : breaks) {
            int durationMinutes = calculateBreakDurationMinutes(breakTimeSpan.startTime(), breakTimeSpan.endTime(), referenceTime);
            breakMinutes += durationMinutes;
            if (!countsAsWorkedBreak(breakTimeSpan.breakType(), lunchCountsAsWorkTime)) {
                nonWorkingBreakMinutes += durationMinutes;
            }
        }

        int workedMinutes = Math.max(0, sessionMinutes - nonWorkingBreakMinutes);
        int extraMinutes = Math.max(0, workedMinutes - targetMinutes);
        int remainingMinutes = Math.max(0, targetMinutes - workedMinutes);
        OffsetDateTime projectedEndTime = status == WorkSessionStatus.COMPLETED || status == WorkSessionStatus.EDITED
                ? endTime
                : referenceTime.plusMinutes(remainingMinutes);

        return new WorkSessionComputation(workedMinutes, breakMinutes, extraMinutes, remainingMinutes, projectedEndTime);
    }

    /**
     * Calculates the duration of a single break interval in minutes.
     */
    public int calculateBreakDurationMinutes(
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            OffsetDateTime referenceTime
    ) {
        OffsetDateTime effectiveEnd = endTime != null ? endTime : referenceTime;
        return safeMinutesBetween(startTime, effectiveEnd);
    }

    /**
     * Returns whether a break type should remain counted as productive time.
     */
    private boolean countsAsWorkedBreak(BreakType breakType, boolean lunchCountsAsWorkTime) {
        return lunchCountsAsWorkTime && breakType == BreakType.LUNCH;
    }

    /**
     * Validates ordering, overlap and lifecycle consistency for a work-session timeline.
     */
    private void validateTimeline(
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            WorkSessionStatus status,
            List<BreakTimeSpan> breaks,
            OffsetDateTime referenceTime
    ) {
        if (startTime == null) {
            throw new InvalidRequestException("The work session must include a start time.");
        }

        if (endTime != null && !endTime.isAfter(startTime)) {
            throw new InvalidRequestException("The work-session end time must be after the start time.");
        }

        long openBreaks = breaks.stream().filter(breakTimeSpan -> breakTimeSpan.endTime() == null).count();
        if (openBreaks > 1) {
            throw new InvalidRequestException("Only one break can remain open at the same time.");
        }

        if (status == WorkSessionStatus.ACTIVE && openBreaks > 0) {
            throw new InvalidRequestException("An active session cannot contain an open break.");
        }

        if (status == WorkSessionStatus.PAUSED && openBreaks != 1) {
            throw new InvalidRequestException("A paused session must contain exactly one open break.");
        }

        if ((status == WorkSessionStatus.COMPLETED || status == WorkSessionStatus.EDITED) && endTime == null) {
            throw new InvalidRequestException("A closed or edited session must include an end time.");
        }

        if ((status == WorkSessionStatus.COMPLETED || status == WorkSessionStatus.EDITED) && openBreaks > 0) {
            throw new InvalidRequestException("A closed or edited session cannot contain open breaks.");
        }

        List<BreakTimeSpan> orderedBreaks = breaks.stream()
                .sorted(Comparator.comparing(BreakTimeSpan::startTime))
                .toList();

        OffsetDateTime previousBreakEffectiveEnd = null;
        for (BreakTimeSpan breakTimeSpan : orderedBreaks) {
            if (breakTimeSpan.startTime() == null) {
                throw new InvalidRequestException("Every break must include a start time.");
            }

            if (breakTimeSpan.startTime().isBefore(startTime)) {
                throw new InvalidRequestException("Breaks cannot start before the work session starts.");
            }

            if (breakTimeSpan.endTime() != null && !breakTimeSpan.endTime().isAfter(breakTimeSpan.startTime())) {
                throw new InvalidRequestException("Each break end time must be after its start time.");
            }

            if (endTime != null && !breakTimeSpan.startTime().isBefore(endTime)) {
                throw new InvalidRequestException("Breaks must stay inside the work-session boundaries.");
            }

            if (endTime != null && breakTimeSpan.endTime() != null && breakTimeSpan.endTime().isAfter(endTime)) {
                throw new InvalidRequestException("Breaks must finish before the work session ends.");
            }

            OffsetDateTime effectiveBreakEnd = breakTimeSpan.endTime() != null ? breakTimeSpan.endTime() : referenceTime;
            if (previousBreakEffectiveEnd != null && previousBreakEffectiveEnd.isAfter(breakTimeSpan.startTime())) {
                throw new InvalidRequestException("Breaks cannot overlap each other.");
            }
            previousBreakEffectiveEnd = effectiveBreakEnd;
        }
    }

    /**
     * Computes minute differences defensively using whole minutes only.
     */
    private int safeMinutesBetween(OffsetDateTime startTime, OffsetDateTime endTime) {
        long minutes = ChronoUnit.MINUTES.between(startTime, endTime);
        if (minutes < 0) {
            throw new InvalidRequestException("Time ranges cannot produce negative durations.");
        }
        if (minutes > Integer.MAX_VALUE) {
            throw new InvalidRequestException("The calculated duration exceeds the supported range.");
        }
        return (int) minutes;
    }
}
