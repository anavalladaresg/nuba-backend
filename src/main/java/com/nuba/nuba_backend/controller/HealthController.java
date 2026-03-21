package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.HealthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight liveness endpoint independent from Spring Boot Actuator.
 */
@RestController
@Tag(name = "Health", description = "Endpoints públicos de salud del servicio")
public class HealthController {

    /**
     * Returns a minimal status payload used by external probes.
     */
    @GetMapping("/health")
    @Operation(summary = "Comprobar salud", description = "Devuelve un estado mínimo para sondas de liveness.")
    @ApiResponse(responseCode = "200", description = "Servicio disponible")
    public HealthResponse health() {
        return new HealthResponse("UP");
    }
}
