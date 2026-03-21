package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.CalendarMonthResponse;
import com.nuba.nuba_backend.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes month-calendar aggregates for the authenticated user.
 */
@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
@Validated
@Tag(name = "Calendar", description = "Calendario mensual agregado del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class CalendarController {

    private final CalendarService calendarService;

    @GetMapping("/month")
    @Operation(summary = "Obtener calendario mensual", description = "Devuelve información agregada por día para el mes solicitado.")
    @ApiResponse(responseCode = "200", description = "Calendario recuperado")
    @ApiResponse(responseCode = "400", description = "Mes inválido")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public CalendarMonthResponse getMonth(
            @RequestParam @Min(2000) @Max(3000) int year,
            @RequestParam @Min(1) @Max(12) int month
    ) {
        return calendarService.getMonth(year, month);
    }
}
