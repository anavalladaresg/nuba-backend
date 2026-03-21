package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.NotificationSettingsResponse;
import com.nuba.nuba_backend.dto.UpdateNotificationSettingsRequest;
import com.nuba.nuba_backend.service.NotificationSettingsService;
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
 * Exposes reminder preference endpoints for the authenticated user.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Preferencias de recordatorios del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class NotificationSettingsController {

    private final NotificationSettingsService notificationSettingsService;

    @GetMapping("/settings")
    @Operation(summary = "Obtener preferencias de recordatorios", description = "Devuelve la configuración actual de recordatorios del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Preferencias recuperadas")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public NotificationSettingsResponse getSettings() {
        return notificationSettingsService.getSettings();
    }

    @PutMapping("/settings")
    @Operation(summary = "Actualizar preferencias de recordatorios", description = "Actualiza la configuración de recordatorios del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Preferencias actualizadas")
    @ApiResponse(responseCode = "400", description = "Petición inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public NotificationSettingsResponse updateSettings(@Valid @RequestBody UpdateNotificationSettingsRequest request) {
        return notificationSettingsService.updateSettings(request);
    }
}
