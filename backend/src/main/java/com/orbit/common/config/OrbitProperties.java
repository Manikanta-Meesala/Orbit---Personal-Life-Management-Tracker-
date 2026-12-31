package com.orbit.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "orbit")
public record OrbitProperties(
        Jwt jwt,
        Cookie cookie,
        Cors cors,
        Storage storage,
        Ai ai
) {
    public record Jwt(
            String secret,
            long accessExpirationSeconds,
            long refreshExpirationDays,
            String issuer
    ) {}

    public record Cookie(
            boolean secure,
            String sameSite,
            String refreshName,
            String refreshPath
    ) {}

    public record Cors(
            List<String> allowedOrigins
    ) {}

    public record Storage(
            String provider,
            String localDir,
            String supabaseUrl,
            String supabaseServiceRoleKey,
            String supabaseBucket
    ) {}

    public record Ai(
            boolean enabled
    ) {}
}

