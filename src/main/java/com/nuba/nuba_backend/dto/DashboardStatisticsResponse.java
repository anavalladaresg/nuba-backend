package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Dashboard payload with the current day, week and month snapshots.
 */
public record DashboardStatisticsResponse(
        @Schema(description = "Resumen agregado del día actual.")
        DailyWorkSummaryResponse today,
        @Schema(description = "Resumen agregado de la semana actual.")
        StatisticsSummaryResponse currentWeek,
        @Schema(description = "Resumen agregado del mes actual.")
        StatisticsSummaryResponse currentMonth,
        @Schema(description = "Sesión abierta actual si existe.", nullable = true)
        WorkSessionResponse openSession
) {
}
