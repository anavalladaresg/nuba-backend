package com.nuba.nuba_backend.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jwt.JWTParser;
import java.text.ParseException;
import java.time.Clock;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

/**
 * Enables a local-only JWT flow so the backend can be tested without a frontend.
 */
@Configuration
@Profile("local")
@EnableConfigurationProperties(LocalDevelopmentJwtProperties.class)
public class LocalDevelopmentSecurityConfiguration {

    /**
     * Exposes the encoder used to sign local development JWTs with the configured shared secret.
     */
    @Bean
    public JwtEncoder localDevelopmentJwtEncoder(LocalDevelopmentJwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(properties)));
    }

    /**
     * Builds a decoder that accepts local tokens and, when configured, Clerk tokens as well.
     */
    @Bean
    public JwtDecoder jwtDecoder(
            LocalDevelopmentJwtProperties localDevelopmentJwtProperties,
            ClerkJwtProperties clerkJwtProperties,
            Clock clock
    ) {
        JwtDecoder localDecoder = buildLocalDecoder(localDevelopmentJwtProperties, clock);
        JwtDecoder clerkDecoder = buildClerkDecoder(clerkJwtProperties);

        if (clerkDecoder == null) {
            return localDecoder;
        }

        return token -> decodeForLocalProfile(token, localDevelopmentJwtProperties, localDecoder, clerkDecoder);
    }

    /**
     * Chooses the appropriate decoder by inspecting the token issuer and falling back gracefully when absent.
     */
    private Jwt decodeForLocalProfile(
            String token,
            LocalDevelopmentJwtProperties properties,
            JwtDecoder localDecoder,
            JwtDecoder clerkDecoder
    ) {
        String issuer = extractIssuer(token);
        if (properties.getIssuer().equals(issuer)) {
            return localDecoder.decode(token);
        }

        if (StringUtils.hasText(issuer)) {
            return clerkDecoder.decode(token);
        }

        try {
            return localDecoder.decode(token);
        } catch (JwtException localException) {
            return clerkDecoder.decode(token);
        }
    }

    /**
     * Builds the local HS256 decoder and enforces issuer and timestamp validation.
     */
    private JwtDecoder buildLocalDecoder(LocalDevelopmentJwtProperties properties, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(properties))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(clock);

        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                timestampValidator,
                new JwtIssuerValidator(properties.getIssuer())
        );
        decoder.setJwtValidator(validator);
        return decoder;
    }

    /**
     * Builds an optional Clerk decoder from the configured JWK Set URI or issuer metadata.
     */
    private JwtDecoder buildClerkDecoder(ClerkJwtProperties clerkJwtProperties) {
        if (StringUtils.hasText(clerkJwtProperties.getJwkSetUri())) {
            return NimbusJwtDecoder.withJwkSetUri(clerkJwtProperties.getJwkSetUri()).build();
        }

        if (StringUtils.hasText(clerkJwtProperties.getIssuerUri())) {
            return org.springframework.security.oauth2.jwt.JwtDecoders.fromIssuerLocation(
                    clerkJwtProperties.getIssuerUri()
            );
        }

        return null;
    }

    /**
     * Derives the symmetric signing key used by the local development JWT flow.
     */
    private SecretKey secretKey(LocalDevelopmentJwtProperties properties) {
        byte[] keyBytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    /**
     * Extracts the issuer claim without fully validating the token.
     */
    private String extractIssuer(String token) {
        try {
            return JWTParser.parse(token).getJWTClaimsSet().getIssuer();
        } catch (ParseException exception) {
            return null;
        }
    }
}
