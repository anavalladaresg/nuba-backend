package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.DashboardStatisticsResponse;
import com.nuba.nuba_backend.dto.MonthlyStatisticsResponse;
import com.nuba.nuba_backend.dto.WeeklyStatisticsResponse;
import com.nuba.nuba_backend.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes weekly, monthly and dashboard statistics for the authenticated user.
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
@Validated
@Tag(name = "Statistics", description = "Estadísticas semanales, mensuales y de dashboard")
@SecurityRequirement(name = "bearerAuth")
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/weekly")
    @Operation(summary = "Obtener estadísticas semanales", description = "Devuelve el resumen agregado de una semana completa de lunes a domingo.")
    @ApiResponse(responseCode = "200", description = "Estadísticas semanales recuperadas")
    @ApiResponse(responseCode = "400", description = "Semana inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public WeeklyStatisticsResponse getWeekly(
            @RequestParam(name = "weekStart", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart
    ) {
        return statisticsService.getWeekly(weekStart);
    }

    @GetMapping("/monthly")
    @Operation(summary = "Obtener estadísticas mensuales", description = "Devuelve el resumen agregado del mes solicitado o del mes actual si no se indican parámetros.")
    @ApiResponse(responseCode = "200", description = "Estadísticas mensuales recuperadas")
    @ApiResponse(responseCode = "400", description = "Mes inválido")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public MonthlyStatisticsResponse getMonthly(
            @RequestParam(name = "year", required = false) @Min(2000) @Max(3000) Integer year,
            @RequestParam(name = "month", required = false) @Min(1) @Max(12) Integer month
    ) {
        return statisticsService.getMonthly(year, month);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Obtener dashboard", description = "Devuelve el resumen del día actual, la semana actual, el mes actual y la sesión abierta si existe.")
    @ApiResponse(responseCode = "200", description = "Dashboard recuperado")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public DashboardStatisticsResponse getDashboard() {
        return statisticsService.getDashboard();
    }
}
