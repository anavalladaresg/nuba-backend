package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request used to update the user's core work settings.
 */
public record UpdateUserSettingsRequest(
        @Schema(description = "Indica si el usuario usa la misma carga horaria para todos los días laborables.", example = "true")
        @NotNull Boolean sameHoursEachDay,
        @Schema(description = "Zona horaria IANA del usuario.", example = "Europe/Madrid")
        @NotBlank String timeZone
) {
}
