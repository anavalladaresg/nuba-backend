package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.CurrentUserResponse;
import com.nuba.nuba_backend.dto.DailyGoalsResponse;
import com.nuba.nuba_backend.dto.UpdateDailyGoalsRequest;
import com.nuba.nuba_backend.dto.UpdateUserSettingsRequest;
import com.nuba.nuba_backend.dto.UserSettingsResponse;
import com.nuba.nuba_backend.service.UserSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the authenticated user's profile, preferences and daily goal endpoints.
 */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@Tag(name = "Current User", description = "Perfil, ajustes y objetivos del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class CurrentUserController {

    /**
     * Application service that reads and updates the authenticated user's settings.
     */
    private final UserSettingsService userSettingsService;

    /**
     * Returns the current business user profile together with settings.
     */
    @GetMapping
    @Operation(summary = "Obtener perfil actual", description = "Devuelve el perfil interno del usuario autenticado y su configuración actual.")
    @ApiResponse(responseCode = "200", description = "Perfil recuperado")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public CurrentUserResponse getCurrentUser() {
        return userSettingsService.getCurrentUserProfile();
    }

    /**
     * Returns the authenticated user's work settings.
     */
    @GetMapping("/settings")
    @Operation(summary = "Obtener ajustes", description = "Devuelve la configuración de trabajo del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Ajustes recuperados")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public UserSettingsResponse getSettings() {
        return userSettingsService.getSettings();
    }

    /**
     * Updates the authenticated user's work settings.
     */
    @PutMapping("/settings")
    @Operation(summary = "Actualizar ajustes", description = "Actualiza la zona horaria y la preferencia de horas iguales por día.")
    @ApiResponse(responseCode = "200", description = "Ajustes actualizados")
    @ApiResponse(responseCode = "400", description = "Petición inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public UserSettingsResponse updateSettings(@Valid @RequestBody UpdateUserSettingsRequest request) {
        return userSettingsService.updateSettings(request);
    }

    /**
     * Returns the configured daily targets for all weekdays.
     */
    @GetMapping("/daily-goals")
    @Operation(summary = "Obtener objetivos diarios", description = "Devuelve los objetivos de minutos para los siete días de la semana.")
    @ApiResponse(responseCode = "200", description = "Objetivos recuperados")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public DailyGoalsResponse getDailyGoals() {
        return userSettingsService.getDailyGoals();
    }

    /**
     * Replaces the authenticated user's daily targets for the full week.
     */
    @PutMapping("/daily-goals")
    @Operation(summary = "Actualizar objetivos diarios", description = "Sustituye la planificación semanal completa del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Objetivos actualizados")
    @ApiResponse(responseCode = "400", description = "Petición inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public DailyGoalsResponse updateDailyGoals(@Valid @RequestBody UpdateDailyGoalsRequest request) {
        return userSettingsService.updateDailyGoals(request);
    }
}
