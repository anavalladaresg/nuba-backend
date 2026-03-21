package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Monthly statistics response.
 */
public record MonthlyStatisticsResponse(
        @Schema(description = "Año consultado.", example = "2026")
        int year,
        @Schema(description = "Mes consultado.", example = "3")
        int month,
        @Schema(description = "Totales agregados del mes.")
        StatisticsSummaryResponse totals,
        @Schema(description = "Detalle diario del mes.")
        List<CalendarDayResponse> days
) {
}
