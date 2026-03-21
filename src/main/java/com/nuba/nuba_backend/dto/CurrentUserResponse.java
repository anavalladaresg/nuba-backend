package com.nuba.nuba_backend.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API payload that represents the authenticated business user.
 */
public record CurrentUserResponse(
        UUID id,
        String clerkUserId,
        String email,
        String displayName,
        OffsetDateTime createdAt,
        UserSettingsResponse settings
) {
}
