package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API payload that describes a work session visible to the client.
 */
public record WorkSessionResponse(
        @Schema(description = "Identificador interno de la sesión.", example = "c88ee6b8-92d5-4956-9665-4f92e7ba8b3f")
        UUID id,
        @Schema(description = "Fecha de negocio a la que pertenece la sesión.", example = "2026-03-20")
        LocalDate workDate,
        @Schema(description = "Instante en el que la sesión fue iniciada.", example = "2026-03-20T08:00:00Z")
        OffsetDateTime startedAt,
        @Schema(description = "Instante en el que la sesión fue finalizada.", example = "2026-03-20T17:05:00Z", nullable = true)
        OffsetDateTime endedAt,
        @Schema(description = "Objetivo aplicable al día de la sesión en minutos.", example = "480")
        int targetMinutes,
        @Schema(description = "Minutos efectivos trabajados.", example = "455")
        int workedMinutes,
        @Schema(description = "Minutos totales pausados.", example = "35")
        int breakMinutes,
        @Schema(description = "Minutos por encima del objetivo del día.", example = "0")
        int extraMinutes,
        @Schema(description = "Predicción de hora de salida si la sesión sigue abierta.", example = "2026-03-20T17:00:00Z", nullable = true)
        OffsetDateTime projectedEndAt,
        @Schema(description = "Indica si la sesión sigue abierta.", example = "true")
        boolean active,
        @Schema(description = "Estado actual de la sesión.", example = "ACTIVE")
        String status,
        @Schema(description = "Notas asociadas a la sesión.", example = "Salida antes por médico.", nullable = true)
        String notes
) {
}
