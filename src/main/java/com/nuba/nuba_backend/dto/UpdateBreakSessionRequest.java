package com.nuba.nuba_backend.dto;

import com.nuba.nuba_backend.entity.BreakType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Mutable representation of a single break interval during manual edits.
 */
public record UpdateBreakSessionRequest(
        @Schema(description = "Identificador de una pausa existente. Omitir para crear una nueva.", example = "4bb2712f-1c8c-442b-a560-a2fb27ab24b8", nullable = true)
        UUID id,
        @Schema(description = "Tipo lógico de pausa.", example = "LUNCH")
        @NotNull BreakType breakType,
        @Schema(description = "Instante de inicio de la pausa.", example = "2026-03-20T12:00:00Z")
        @NotNull OffsetDateTime startTime,
        @Schema(description = "Instante de fin de la pausa.", example = "2026-03-20T12:30:00Z", nullable = true)
        OffsetDateTime endTime
) {
}
