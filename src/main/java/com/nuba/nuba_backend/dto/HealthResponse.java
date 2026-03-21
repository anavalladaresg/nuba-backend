package com.nuba.nuba_backend.dto;

/**
 * Response payload returned by the liveness endpoint.
 */
public record HealthResponse(String status) {
}
