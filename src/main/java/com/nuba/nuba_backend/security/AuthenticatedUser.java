package com.nuba.nuba_backend.security;

/**
 * Minimal authenticated user data extracted from the Clerk JWT and needed by the backend.
 */
public record AuthenticatedUser(
        String clerkUserId,
        String email,
        String displayName
) {
}
