package com.nuba.nuba_backend.dto;

import java.time.Instant;

/**
 * Response returned by the local-only token issuing endpoint.
 */
public record LocalDevelopmentTokenResponse(
        String tokenType,
        String accessToken,
        Instant expiresAt,
        String subject,
        String email,
        String issuer
) {
}
