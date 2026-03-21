package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * Aggregated statistics for a date range.
 */
public record StatisticsSummaryResponse(
        @Schema(description = "Fecha inicial agregada.", example = "2026-03-16")
        LocalDate from,
        @Schema(description = "Fecha final agregada.", example = "2026-03-22")
        LocalDate to,
        @Schema(description = "Objetivo total del rango en minutos.", example = "2400")
        int targetMinutes,
        @Schema(description = "Minutos trabajados en el rango.", example = "2315")
        int workedMinutes,
        @Schema(description = "Minutos pausados en el rango.", example = "175")
        int breakMinutes,
        @Schema(description = "Minutos extra del rango.", example = "45")
        int extraMinutes,
        @Schema(description = "Minutos pendientes respecto al objetivo del rango.", example = "85")
        int remainingMinutes,
        @Schema(description = "Número total de sesiones en el rango.", example = "5")
        int totalSessions,
        @Schema(description = "Número de días con trabajo registrado.", example = "5")
        int workedDays,
        @Schema(description = "Porcentaje de cumplimiento sobre el objetivo del rango.", example = "96.46")
        double completionRate
) {
}
