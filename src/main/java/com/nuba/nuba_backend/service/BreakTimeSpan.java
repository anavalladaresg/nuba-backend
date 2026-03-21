package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.entity.BreakType;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Immutable break interval representation used during calculations.
 */
public record BreakTimeSpan(
        UUID id,
        BreakType breakType,
        OffsetDateTime startTime,
        OffsetDateTime endTime
) {
}
