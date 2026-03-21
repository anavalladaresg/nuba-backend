package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * API view of the user's current work settings.
 */
public record UserSettingsResponse(
        @Schema(description = "Indica si el usuario usa la misma carga horaria para todos los días laborables.", example = "true")
        boolean sameHoursEachDay,
        @Schema(description = "Zona horaria IANA asociada al usuario.", example = "Europe/Madrid")
        String timeZone,
        @Schema(description = "Indica si la pausa de comida cuenta como tiempo trabajado.", example = "false")
        boolean lunchBreakCountsAsWork,
        @Schema(description = "Valor compartido de minutos diarios cuando todos los días laborables tienen el mismo objetivo.", example = "480", nullable = true)
        Integer defaultDailyMinutes
) {
}
