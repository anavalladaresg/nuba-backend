package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes export endpoints for the authenticated user's work sessions.
 */
@RestController
@RequestMapping("/api/exports")
@RequiredArgsConstructor
@Tag(name = "Exports", description = "Exportaciones CSV y PDF del historial de fichajes")
@SecurityRequirement(name = "bearerAuth")
public class ExportController {

    private final ExportService exportService;

    @GetMapping(value = "/csv", produces = "text/csv")
    @Operation(summary = "Exportar historial a CSV", description = "Genera un CSV del rango indicado de jornadas.")
    @ApiResponse(responseCode = "200", description = "CSV generado")
    @ApiResponse(responseCode = "400", description = "Rango inválido")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"work-sessions-" + from + "-" + to + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(exportService.exportCsv(from, to));
    }

    @GetMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Exportar historial a PDF", description = "Genera un PDF resumido del rango indicado de jornadas.")
    @ApiResponse(responseCode = "200", description = "PDF generado")
    @ApiResponse(responseCode = "400", description = "Rango inválido")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"work-sessions-" + from + "-" + to + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(exportService.exportPdf(from, to));
    }
}
