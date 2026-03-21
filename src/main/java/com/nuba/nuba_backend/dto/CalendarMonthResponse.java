package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Aggregated calendar payload for a full month.
 */
public record CalendarMonthResponse(
        @Schema(description = "Año consultado.", example = "2026")
        int year,
        @Schema(description = "Mes consultado en formato numérico.", example = "3")
        int month,
        @Schema(description = "Días agregados del mes.")
        List<CalendarDayResponse> days
) {
}
