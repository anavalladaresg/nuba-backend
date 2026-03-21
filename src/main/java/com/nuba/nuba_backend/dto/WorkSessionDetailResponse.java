package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Detailed work-session response with break, timeline and audit information.
 */
public record WorkSessionDetailResponse(
        @Schema(description = "Sesión solicitada.")
        WorkSessionResponse session,
        @Schema(description = "Resumen agregado del día al que pertenece la sesión.")
        DailyWorkSummaryResponse daySummary,
        @Schema(description = "Pausas registradas dentro de la sesión.")
        List<BreakSessionResponse> breaks,
        @Schema(description = "Timeline completo del día al que pertenece la sesión.")
        List<WorkTimelineEventResponse> timeline,
        @Schema(description = "Auditoría de ediciones manuales de la sesión.")
        List<ManualEditLogResponse> manualEdits
) {
}
