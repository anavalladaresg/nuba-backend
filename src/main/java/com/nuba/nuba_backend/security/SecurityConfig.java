package com.nuba.nuba_backend.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

/**
 * Stateless resource server configuration for Clerk-issued JWTs.
 */
@Configuration
@EnableConfigurationProperties(ClerkJwtProperties.class)
public class SecurityConfig {

    /**
     * Configures the application as a stateless REST API secured by JWT bearer tokens.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RestAuthenticationEntryPoint restAuthenticationEntryPoint,
            RestAccessDeniedHandler restAccessDeniedHandler
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler)
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/health").permitAll()
                        .requestMatchers("/v3/api-docs/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers("/dev/auth/token").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2ResourceServer -> oauth2ResourceServer.jwt(Customizer.withDefaults()));

        return http.build();
    }

    /**
     * Builds the production JWT decoder from Clerk configuration when the local profile is not active.
     */
    @Bean
    @Profile("!local")
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder jwtDecoder(ClerkJwtProperties clerkJwtProperties) {
        if (StringUtils.hasText(clerkJwtProperties.getJwkSetUri())) {
            return NimbusJwtDecoder.withJwkSetUri(clerkJwtProperties.getJwkSetUri()).build();
        }

        if (StringUtils.hasText(clerkJwtProperties.getIssuerUri())) {
            return JwtDecoders.fromIssuerLocation(clerkJwtProperties.getIssuerUri());
        }

        return token -> {
            throw new JwtException("JWT validation is not configured. Set CLERK_ISSUER_URI or CLERK_JWK_SET_URI.");
        };
    }
}
