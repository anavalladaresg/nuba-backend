package com.nuba.nuba_backend.dto;

import java.time.DayOfWeek;

/**
 * One daily target entry in the weekly goals response.
 */
public record DailyGoalItemResponse(
        DayOfWeek dayOfWeek,
        int targetMinutes
) {
}
