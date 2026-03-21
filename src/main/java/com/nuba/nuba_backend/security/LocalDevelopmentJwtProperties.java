package com.nuba.nuba_backend.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings for issuing and validating local development JWTs.
 */
@Validated
@ConfigurationProperties(prefix = "nuba.security.local-dev")
@Getter
@Setter
public class LocalDevelopmentJwtProperties {

    /**
     * Issuer value embedded into locally generated JWTs.
     */
    @NotBlank
    private String issuer = "nuba-local-dev";

    /**
     * Shared secret used to sign local development tokens with HS256.
     */
    @NotBlank
    private String secret = "change-this-local-dev-signing-secret-please";

    /**
     * Lifetime of generated development tokens expressed in minutes.
     */
    @Min(1)
    private int tokenValidityMinutes = 120;

    /**
     * Default subject claim used when the caller does not provide one explicitly.
     */
    @NotBlank
    private String defaultSubject = "dev_clerk_user_ana";

    /**
     * Default email claim used for local bootstrap flows.
     */
    @NotBlank
    private String defaultEmail = "ana@nuba.local";

    /**
     * Default display name claim used for local bootstrap flows.
     */
    @NotBlank
    private String defaultName = "Ana Local";
}
