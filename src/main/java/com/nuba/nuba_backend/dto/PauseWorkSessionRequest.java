package com.nuba.nuba_backend.dto;

import com.nuba.nuba_backend.entity.BreakType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request used to pause the current work session and open a new break interval.
 */
public record PauseWorkSessionRequest(
        @Schema(description = "Tipo de pausa que se va a iniciar.", example = "LUNCH")
        @NotNull BreakType breakType
) {
}
