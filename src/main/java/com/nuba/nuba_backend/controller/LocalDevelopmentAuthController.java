package com.nuba.nuba_backend.controller;

import com.nuba.nuba_backend.dto.LocalDevelopmentTokenResponse;
import com.nuba.nuba_backend.security.LocalDevelopmentJwtToken;
import com.nuba.nuba_backend.security.LocalDevelopmentJwtTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Local-only helper endpoint that issues development JWTs for tools such as Insomnia.
 */
@Validated
@RestController
@Profile("local")
@RequestMapping("/dev/auth")
@RequiredArgsConstructor
@Tag(name = "Development", description = "Herramientas locales para desarrollo y pruebas manuales")
public class LocalDevelopmentAuthController {

    /**
     * Service responsible for building local JWTs accepted by the local profile.
     */
    private final LocalDevelopmentJwtTokenService localDevelopmentJwtTokenService;

    /**
     * Issues a development JWT using either the provided claims or configured defaults.
     */
    @GetMapping("/token")
    @Operation(summary = "Emitir token local", description = "Genera un JWT de desarrollo disponible solo cuando el perfil local está activo.")
    @ApiResponse(responseCode = "200", description = "Token generado")
    @ApiResponse(responseCode = "400", description = "Parámetros inválidos")
    public LocalDevelopmentTokenResponse issueToken(
            @RequestParam(required = false) String sub,
            @RequestParam(required = false) @Email String email,
            @RequestParam(required = false) String name
    ) {
        LocalDevelopmentJwtToken token = localDevelopmentJwtTokenService.issueToken(sub, email, name);
        return new LocalDevelopmentTokenResponse(
                "Bearer",
                token.accessToken(),
                token.expiresAt(),
                token.subject(),
                token.email(),
                token.issuer()
        );
    }
}
