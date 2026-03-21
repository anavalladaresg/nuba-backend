package com.nuba.nuba_backend.security;

/**
 * Abstraction that exposes the authenticated Clerk principal in a reusable way.
 */
public interface CurrentUserProvider {

    AuthenticatedUser getCurrentUser();

    default String getCurrentClerkUserId() {
        return getCurrentUser().clerkUserId();
    }
}
