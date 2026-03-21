package com.nuba.nuba_backend.security;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Issues local development JWTs that are accepted only when the local profile is active.
 */
@Service
@Profile("local")
@RequiredArgsConstructor
public class LocalDevelopmentJwtTokenService {

    /**
     * JWT encoder that signs local development tokens.
     */
    private final JwtEncoder jwtEncoder;

    /**
     * Profile-specific defaults and signing settings.
     */
    private final LocalDevelopmentJwtProperties properties;

    /**
     * Clock abstraction used to compute issue and expiry timestamps.
     */
    private final Clock clock;

    /**
     * Issues a JWT using the provided claims or falling back to local development defaults.
     */
    public LocalDevelopmentJwtToken issueToken(String subject, String email, String name) {
        Instant issuedAt = Instant.now(clock);
        Instant expiresAt = issuedAt.plus(properties.getTokenValidityMinutes(), ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(resolve(subject, properties.getDefaultSubject()))
                .claim("email", resolve(email, properties.getDefaultEmail()))
                .claim("name", resolve(name, properties.getDefaultName()))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        return new LocalDevelopmentJwtToken(
                token,
                expiresAt,
                claims.getSubject(),
                claims.getClaimAsString("email"),
                properties.getIssuer()
        );
    }

    /**
     * Returns the non-blank explicit value or the configured fallback.
     */
    private String resolve(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }
}
