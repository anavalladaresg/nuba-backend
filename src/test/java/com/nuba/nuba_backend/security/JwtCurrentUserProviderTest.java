package com.nuba.nuba_backend.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import com.nuba.nuba_backend.security.AuthenticatedUser;
import com.nuba.nuba_backend.exception.UnauthenticatedException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtCurrentUserProviderTest {

    private final JwtCurrentUserProvider currentUserProvider = new JwtCurrentUserProvider();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentClerkUserIdReturnsJwtSubject() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("clerk_user_123")
                .claim("email", "user@example.com")
                .claim("name", "Ana")
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of())
        );

        AuthenticatedUser authenticatedUser = currentUserProvider.getCurrentUser();

        assertThat(authenticatedUser.clerkUserId()).isEqualTo("clerk_user_123");
        assertThat(authenticatedUser.email()).isEqualTo("user@example.com");
        assertThat(authenticatedUser.displayName()).isEqualTo("Ana");
    }

    @Test
    void getCurrentClerkUserIdThrowsWhenAuthenticationIsMissing() {
        assertThatThrownBy(currentUserProvider::getCurrentClerkUserId)
                .isInstanceOf(UnauthenticatedException.class)
                .hasMessage("The current request is not authenticated.");
    }
}
