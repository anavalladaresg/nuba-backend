package com.nuba.nuba_backend.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Encapsulates Clerk JWT settings to keep security configuration explicit
 * and easy to evolve.
 */
@ConfigurationProperties(prefix = "nuba.security.jwt")
@Getter
@Setter
public class ClerkJwtProperties {

    /**
     * Optional Clerk issuer used when Spring should discover the decoder from issuer metadata.
     */
    private String issuerUri;

    /**
     * Optional Clerk JWK Set endpoint used for direct signature verification.
     */
    private String jwkSetUri;
}
