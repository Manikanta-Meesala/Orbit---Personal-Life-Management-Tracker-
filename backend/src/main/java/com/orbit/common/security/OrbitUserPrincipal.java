package com.orbit.common.security;

import java.util.UUID;

public record OrbitUserPrincipal(
        UUID userId,
        String email,
        String role
) {}

