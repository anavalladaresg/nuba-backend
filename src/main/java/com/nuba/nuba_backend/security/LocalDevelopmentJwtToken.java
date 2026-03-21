package com.nuba.nuba_backend.security;

import java.time.Instant;

/**
 * Internal value object returned when a development JWT is issued.
 */
public record LocalDevelopmentJwtToken(
        String accessToken,
        Instant expiresAt,
        String subject,
        String email,
        String issuer
) {
}
