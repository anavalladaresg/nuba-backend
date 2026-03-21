package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.PauseWorkSessionRequest;
import com.nuba.nuba_backend.dto.TodayWorkSessionResponse;
import com.nuba.nuba_backend.dto.UpdateWorkSessionRequest;
import com.nuba.nuba_backend.dto.WorkSessionDetailResponse;
import com.nuba.nuba_backend.dto.WorkSessionHistoryResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.service.WorkSessionQueryService;
import com.nuba.nuba_backend.service.WorkSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes work-session lifecycle operations.
 */
@RestController
@RequestMapping("/api/work-sessions")
@RequiredArgsConstructor
@Validated
@Tag(name = "Work Sessions", description = "Operaciones del ciclo de vida de sesiones de trabajo")
@SecurityRequirement(name = "bearerAuth")
public class WorkSessionController {

    /**
     * Application service that handles work-session lifecycle rules.
     */
    private final WorkSessionService workSessionService;

    /**
     * Read-only queries for work-session history and detail endpoints.
     */
    private final WorkSessionQueryService workSessionQueryService;

    /**
     * Starts a new work session for the authenticated user.
     */
    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Iniciar sesión de trabajo", description = "Crea una nueva sesión activa si el usuario no tiene otra sesión abierta.")
    @ApiResponse(responseCode = "201", description = "Sesión iniciada")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "409", description = "Ya existe una sesión abierta")
    public WorkSessionResponse startWorkSession() {
        return workSessionService.startWorkSession();
    }

    /**
     * Pauses the currently active work session and opens a break.
     */
    @PostMapping("/pause")
    @Operation(summary = "Pausar sesión de trabajo", description = "Abre una nueva pausa dentro de la sesión activa del usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Sesión pausada")
    @ApiResponse(responseCode = "400", description = "Petición inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "409", description = "No existe una sesión activa o la sesión actual no se puede pausar")
    public WorkSessionResponse pauseWorkSession(@Valid @RequestBody PauseWorkSessionRequest request) {
        return workSessionService.pauseWorkSession(request);
    }

    /**
     * Resumes the currently paused work session.
     */
    @PostMapping("/resume")
    @Operation(summary = "Reanudar sesión de trabajo", description = "Cierra la pausa abierta actual y devuelve la sesión a estado activo.")
    @ApiResponse(responseCode = "200", description = "Sesión reanudada")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "409", description = "No existe una sesión pausada que se pueda reanudar")
    public WorkSessionResponse resumeWorkSession() {
        return workSessionService.resumeWorkSession();
    }

    /**
     * Stops the currently open work session.
     */
    @PostMapping("/stop")
    @Operation(summary = "Finalizar sesión de trabajo", description = "Cierra la sesión abierta actual y, si había una pausa abierta, la cierra en el mismo instante.")
    @ApiResponse(responseCode = "200", description = "Sesión finalizada")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "409", description = "No existe una sesión abierta")
    public WorkSessionResponse stopWorkSession() {
        return workSessionService.stopWorkSession();
    }

    /**
     * Returns the current-day summary for the authenticated user.
     */
    @GetMapping("/today")
    @Operation(summary = "Obtener jornada de hoy", description = "Devuelve el resumen agregado del día actual, las sesiones de hoy y su timeline.")
    @ApiResponse(responseCode = "200", description = "Jornada actual recuperada")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public TodayWorkSessionResponse getToday() {
        return workSessionQueryService.getToday();
    }

    /**
     * Returns paginated session history with optional date filters.
     */
    @GetMapping("/history")
    @Operation(summary = "Obtener historial de sesiones", description = "Devuelve el historial paginado de jornadas del usuario autenticado, con filtros opcionales por rango de fechas.")
    @ApiResponse(responseCode = "200", description = "Historial recuperado")
    @ApiResponse(responseCode = "400", description = "Rango o paginación inválidos")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public WorkSessionHistoryResponse getHistory(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return workSessionQueryService.getHistory(from, to, page, size);
    }

    /**
     * Returns the detail of a single session owned by the authenticated user.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de sesión", description = "Devuelve una jornada concreta, sus pausas, auditoría y el timeline completo del día.")
    @ApiResponse(responseCode = "200", description = "Detalle recuperado")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "404", description = "La sesión no existe o no pertenece al usuario")
    public WorkSessionDetailResponse getWorkSession(@PathVariable UUID id) {
        return workSessionQueryService.getWorkSession(id);
    }

    /**
     * Replaces the editable timeline of a closed session and stores an audit trail.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Editar sesión manualmente", description = "Sustituye la jornada cerrada indicada, recalcula todos sus tiempos derivados y registra auditoría en manual_edit_logs.")
    @ApiResponse(responseCode = "200", description = "Sesión editada")
    @ApiResponse(responseCode = "400", description = "Petición inválida")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "404", description = "La sesión no existe o no pertenece al usuario")
    @ApiResponse(responseCode = "409", description = "La sesión abierta no se puede editar")
    public WorkSessionDetailResponse updateWorkSession(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWorkSessionRequest request
    ) {
        return workSessionService.updateWorkSession(id, request);
    }
}
