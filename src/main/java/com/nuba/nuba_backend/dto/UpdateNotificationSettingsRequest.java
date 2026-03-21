package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request used to update reminder preferences for the authenticated user.
 */
public record UpdateNotificationSettingsRequest(
        @Schema(description = "Interruptor maestro de recordatorios inteligentes.", example = "true")
        @NotNull Boolean smartRemindersEnabled,
        @Schema(description = "Indica si deben enviarse recordatorios para iniciar jornada.", example = "true")
        @NotNull Boolean remindStart,
        @Schema(description = "Indica si deben enviarse recordatorios para pausar.", example = "true")
        @NotNull Boolean remindPause,
        @Schema(description = "Indica si deben enviarse recordatorios para cerrar jornada.", example = "true")
        @NotNull Boolean remindStop
) {
}
