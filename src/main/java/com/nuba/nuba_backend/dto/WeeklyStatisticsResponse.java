package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * Weekly statistics response.
 */
public record WeeklyStatisticsResponse(
        @Schema(description = "Lunes de la semana consultada.", example = "2026-03-16")
        LocalDate weekStart,
        @Schema(description = "Domingo de la semana consultada.", example = "2026-03-22")
        LocalDate weekEnd,
        @Schema(description = "Totales agregados de la semana.")
        StatisticsSummaryResponse totals,
        @Schema(description = "Detalle diario de la semana.")
        List<CalendarDayResponse> days
) {
}
