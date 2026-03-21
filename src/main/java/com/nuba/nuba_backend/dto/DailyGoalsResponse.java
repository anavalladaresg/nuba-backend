package com.nuba.nuba_backend.dto;

import java.util.List;

/**
 * Weekly collection of daily target entries.
 */
public record DailyGoalsResponse(List<DailyGoalItemResponse> goals) {
}
