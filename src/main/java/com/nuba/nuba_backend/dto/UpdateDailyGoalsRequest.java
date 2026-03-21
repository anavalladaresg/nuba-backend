package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Request that replaces the full set of weekly target minutes.
 */
public record UpdateDailyGoalsRequest(
        @ArraySchema(arraySchema = @io.swagger.v3.oas.annotations.media.Schema(
                description = "Lista completa de objetivos semanales. Debe incluir exactamente siete elementos, de lunes a domingo."
        ))
        @NotEmpty List<@Valid UpdateDailyGoalItemRequest> goals
) {
}
