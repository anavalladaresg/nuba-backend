package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * API view of the user's reminder preferences.
 */
public record NotificationSettingsResponse(
        @Schema(description = "Interruptor maestro de recordatorios inteligentes.", example = "true")
        boolean smartRemindersEnabled,
        @Schema(description = "Indica si deben enviarse recordatorios para iniciar jornada.", example = "true")
        boolean remindStart,
        @Schema(description = "Indica si deben enviarse recordatorios para pausar.", example = "true")
        boolean remindPause,
        @Schema(description = "Indica si deben enviarse recordatorios para cerrar jornada.", example = "true")
        boolean remindStop
) {
}
