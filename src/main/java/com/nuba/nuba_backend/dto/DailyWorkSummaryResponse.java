package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Aggregated view of a full workday.
 */
public record DailyWorkSummaryResponse(
        @Schema(description = "Fecha de negocio agregada.", example = "2026-03-20")
        LocalDate date,
        @Schema(description = "Objetivo de minutos del día.", example = "480")
        int targetMinutes,
        @Schema(description = "Minutos trabajados acumulados en el día.", example = "455")
        int workedMinutes,
        @Schema(description = "Minutos pausados acumulados en el día.", example = "35")
        int breakMinutes,
        @Schema(description = "Minutos extra acumulados en el día.", example = "0")
        int extraMinutes,
        @Schema(description = "Minutos pendientes para cumplir el objetivo.", example = "25")
        int remainingMinutes,
        @Schema(description = "Hora estimada de salida si hay una sesión abierta.", example = "2026-03-20T17:00:00Z", nullable = true)
        OffsetDateTime projectedEndAt,
        @Schema(description = "Indica si el día cae en fin de semana.", example = "false")
        boolean weekend,
        @Schema(description = "Indica si el día es festivo según calendario.", example = "false")
        boolean holiday,
        @Schema(description = "Nombre del festivo si aplica.", example = "San Isidro", nullable = true)
        String specialDayName,
        @Schema(description = "Número de sesiones registradas en ese día.", example = "1")
        int sessionCount,
        @Schema(description = "Indica si todavía existe una sesión abierta en ese día.", example = "true")
        boolean hasOpenSession
) {
}
