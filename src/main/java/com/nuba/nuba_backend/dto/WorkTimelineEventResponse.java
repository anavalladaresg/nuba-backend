package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Timeline event emitted from the full workday sequence.
 */
public record WorkTimelineEventResponse(
        @Schema(description = "Sesión a la que pertenece el evento.", example = "c88ee6b8-92d5-4956-9665-4f92e7ba8b3f")
        UUID workSessionId,
        @Schema(description = "Pausa asociada cuando el evento representa una pausa.", example = "4bb2712f-1c8c-442b-a560-a2fb27ab24b8", nullable = true)
        UUID breakSessionId,
        @Schema(description = "Tipo de evento del timeline.", example = "BREAK_STARTED")
        String type,
        @Schema(description = "Instante exacto del evento.", example = "2026-03-20T12:00:00Z")
        OffsetDateTime occurredAt
) {
}
