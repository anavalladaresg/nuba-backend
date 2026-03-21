package com.nuba.nuba_backend.dto;

import java.time.Instant;
import java.util.List;

/**
 * Standard JSON error contract returned by the API.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldValidationError> fieldErrors
) {
}
