package com.nuba.nuba_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * Paginated work-session history response.
 */
public record WorkSessionHistoryResponse(
        @Schema(description = "Filtro inferior aplicado por fecha de negocio.", example = "2026-03-01", nullable = true)
        LocalDate from,
        @Schema(description = "Filtro superior aplicado por fecha de negocio.", example = "2026-03-31", nullable = true)
        LocalDate to,
        @Schema(description = "Página actual basada en cero.", example = "0")
        int page,
        @Schema(description = "Tamaño de página solicitado.", example = "20")
        int size,
        @Schema(description = "Número total de elementos disponibles.", example = "42")
        long totalElements,
        @Schema(description = "Número total de páginas.", example = "3")
        int totalPages,
        @Schema(description = "Contenido paginado del historial.")
        List<WorkSessionResponse> items
) {
}
