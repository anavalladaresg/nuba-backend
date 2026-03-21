package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Current-day response for the authenticated user.
 */
public record TodayWorkSessionResponse(
        @Schema(description = "Resumen agregado del día actual.")
        DailyWorkSummaryResponse summary,
        @Schema(description = "Indica si la jornada abierta actual está en pausa.", example = "true")
        boolean paused,
        @Schema(description = "Pausa activa actual si la jornada está pausada.", nullable = true)
        BreakSessionResponse activeBreak,
        @Schema(description = "Sesiones registradas hoy, ordenadas por hora de inicio.")
        List<WorkSessionResponse> sessions,
        @Schema(description = "Timeline completo del día actual.")
        List<WorkTimelineEventResponse> timeline
) {
}
