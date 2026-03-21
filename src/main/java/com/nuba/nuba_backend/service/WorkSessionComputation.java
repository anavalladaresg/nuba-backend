package com.nuba.nuba_backend.service;

import java.time.OffsetDateTime;

/**
 * Result of recalculating a work session timeline.
 */
public record WorkSessionComputation(
        int workedMinutes,
        int breakMinutes,
        int extraMinutes,
        int remainingMinutes,
        OffsetDateTime projectedEndTime
) {
}
