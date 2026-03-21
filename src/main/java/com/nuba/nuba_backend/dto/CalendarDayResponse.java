package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * Aggregated month-calendar entry for a single business date.
 */
public record CalendarDayResponse(
        @Schema(description = "Fecha representada.", example = "2026-03-20")
        LocalDate date,
        @Schema(description = "Objetivo de minutos del día.", example = "480")
        int targetMinutes,
        @Schema(description = "Minutos trabajados acumulados en el día.", example = "455")
        int workedMinutes,
        @Schema(description = "Minutos pausados acumulados en el día.", example = "35")
        int breakMinutes,
        @Schema(description = "Minutos extra acumulados en el día.", example = "0")
        int extraMinutes,
        @Schema(description = "Minutos pendientes para alcanzar el objetivo.", example = "25")
        int remainingMinutes,
        @Schema(description = "Indica si cae en fin de semana.", example = "false")
        boolean weekend,
        @Schema(description = "Indica si el día es festivo.", example = "false")
        boolean holiday,
        @Schema(description = "Nombre del festivo si aplica.", example = "San José", nullable = true)
        String specialDayName,
        @Schema(description = "Número de sesiones registradas en esa fecha.", example = "1")
        int sessionCount,
        @Schema(description = "Indica si existe una sesión todavía abierta ese día.", example = "false")
        boolean hasOpenSession,
        @Schema(description = "Estado de la última sesión del día.", example = "COMPLETED", nullable = true)
        String latestStatus
) {
}
