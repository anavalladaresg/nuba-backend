package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API view of a break interval inside a work session.
 */
public record BreakSessionResponse(
        @Schema(description = "Identificador interno de la pausa.", example = "4bb2712f-1c8c-442b-a560-a2fb27ab24b8")
        UUID id,
        @Schema(description = "Tipo lógico de pausa.", example = "LUNCH")
        String breakType,
        @Schema(description = "Instante de inicio de la pausa.", example = "2026-03-20T12:00:00Z")
        OffsetDateTime startedAt,
        @Schema(description = "Instante de fin de la pausa.", example = "2026-03-20T12:30:00Z", nullable = true)
        OffsetDateTime endedAt,
        @Schema(description = "Duración total de la pausa en minutos.", example = "30")
        int durationMinutes,
        @Schema(description = "Indica si la pausa sigue abierta.", example = "false")
        boolean open
) {
}
