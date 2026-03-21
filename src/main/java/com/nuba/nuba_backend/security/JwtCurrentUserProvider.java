package com.nuba.nuba_backend.security;

import com.nuba.nuba_backend.exception.UnauthenticatedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Reads the authenticated Clerk user id from the JWT {@code sub} claim.
 */
@Component
public class JwtCurrentUserProvider implements CurrentUserProvider {

    /**
     * Extracts the minimal business identity required by the backend from the current JWT.
     */
    @Override
    public AuthenticatedUser getCurrentUser() {
        Jwt jwt = getRequiredJwt();
        String clerkUserId = jwt.getSubject();
        if (!StringUtils.hasText(clerkUserId)) {
            throw new UnauthenticatedException("The authenticated token does not contain a valid subject.");
        }

        return new AuthenticatedUser(
                clerkUserId,
                firstTextClaim(jwt, "email", "email_address", "primary_email_address"),
                firstTextClaim(jwt, "name", "full_name", "username", "preferred_username")
        );
    }

    /**
     * Returns the authenticated JWT principal or fails with an API-friendly unauthenticated error.
     */
    private Jwt getRequiredJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthenticatedException("The current request is not authenticated.");
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof Jwt jwt)) {
            throw new UnauthenticatedException("The authenticated principal does not contain a JWT.");
        }

        return jwt;
    }

    /**
     * Returns the first non-blank claim value among the supported aliases.
     */
    private String firstTextClaim(Jwt jwt, String... claimNames) {
        for (String claimName : claimNames) {
            String value = jwt.getClaimAsString(claimName);
            if (StringUtils.hasText(value)) {
                return value;
            }
        }

        return null;
    }
}
