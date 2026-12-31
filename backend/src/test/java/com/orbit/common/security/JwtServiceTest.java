package com.orbit.common.security;

import com.orbit.common.config.OrbitProperties;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private final OrbitProperties properties = new OrbitProperties(
            new OrbitProperties.Jwt(
                    "dGVzdC1zZWNyZXQta2V5LWZvci1vcmJpdC1qd3QtdW5pdC1hbmQtaW50ZWdyYXRpb24tdGVzdHMtMjAyNg==",
                    300,
                    7,
                    "orbit-api"
            ),
            new OrbitProperties.Cookie(false, "Lax", "orbit_refresh_token", "/api/v1/auth"),
            new OrbitProperties.Cors(List.of("http://localhost:5173")),
            new OrbitProperties.Storage("local", "./target/test-storage", "", "", ""),
            new OrbitProperties.Ai(false)
    );

    private final JwtService jwtService = new JwtService(properties);

    @Test
    void generatesAndParsesValidAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "user@orbit.dev", "USER");

        Optional<OrbitUserPrincipal> parsed = jwtService.parseAccessToken(token);
        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(userId);
        assertThat(parsed.get().email()).isEqualTo("user@orbit.dev");
        assertThat(parsed.get().role()).isEqualTo("USER");
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateAccessToken(UUID.randomUUID(), "user@orbit.dev", "USER");
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThat(jwtService.parseAccessToken(tampered)).isEmpty();
    }
}

