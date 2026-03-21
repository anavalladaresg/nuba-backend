package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Request used to replace the editable timeline of a closed work session.
 */
public record UpdateWorkSessionRequest(
        @Schema(description = "Nuevo instante de inicio de la jornada.", example = "2026-03-20T08:00:00Z")
        @NotNull OffsetDateTime startTime,
        @Schema(description = "Nuevo instante de fin de la jornada.", example = "2026-03-20T17:05:00Z", nullable = true)
        OffsetDateTime endTime,
        @Schema(description = "Notas opcionales asociadas a la jornada.", example = "Corregido por olvido en la salida.", nullable = true)
        @Size(max = 2000) String notes,
        @Schema(description = "Motivo de auditoría para la corrección manual.", example = "Olvidé fichar al salir.")
        @NotBlank @Size(max = 1000) String reason,
        @Schema(description = "Lista completa de pausas que debe quedar registrada tras la edición.")
        @NotNull @Valid List<UpdateBreakSessionRequest> breaks
) {
}
