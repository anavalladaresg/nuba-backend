package com.nuba.nuba_backend.dto;

/**
 * Validation error associated with a concrete request field.
 */
public record FieldValidationError(String field, String message) {
}
