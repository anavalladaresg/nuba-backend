package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import com.nuba.nuba_backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Bridges the authenticated Clerk user and the internal business user model.
 */
@Service
@RequiredArgsConstructor
public class CurrentAppUserService {

    /**
     * Extracts the authenticated principal from the current security context.
     */
    private final CurrentUserProvider currentUserProvider;

    /**
     * Ensures the principal is backed by a fully initialized internal user aggregate.
     */
    private final UserBootstrapService userBootstrapService;

    /**
     * Returns the current internal user, creating bootstrap records on first access.
     */
    public AppUser getCurrentUser() {
        AuthenticatedUser authenticatedUser = currentUserProvider.getCurrentUser();
        return userBootstrapService.getOrCreateUser(authenticatedUser);
    }
}
