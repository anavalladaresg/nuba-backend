package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API payload that exposes an audit entry for manual session edits.
 */
public record ManualEditLogResponse(
        @Schema(description = "Identificador del registro de auditoría.", example = "7303af25-a9da-4df5-b7ef-fdf40fc331f0")
        UUID id,
        @Schema(description = "Campo o segmento modificado.", example = "workSession.startTime")
        String fieldChanged,
        @Schema(description = "Valor previo serializado.", example = "2026-03-20T08:05:00Z", nullable = true)
        String oldValue,
        @Schema(description = "Valor nuevo serializado.", example = "2026-03-20T08:00:00Z", nullable = true)
        String newValue,
        @Schema(description = "Motivo indicado para la edición manual.", example = "Olvidé fichar al entrar.", nullable = true)
        String reason,
        @Schema(description = "Instante en el que se registró la edición.", example = "2026-03-21T10:15:00Z")
        OffsetDateTime editedAt
) {
}
