package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.DayOfWeek;

/**
 * Request item used to update the target minutes for one weekday.
 */
public record UpdateDailyGoalItemRequest(
        @Schema(description = "Día de la semana al que aplica el objetivo.", example = "MONDAY")
        @NotNull DayOfWeek dayOfWeek,
        @Schema(description = "Objetivo diario de trabajo expresado en minutos.", example = "480")
        @PositiveOrZero int targetMinutes
) {
}
