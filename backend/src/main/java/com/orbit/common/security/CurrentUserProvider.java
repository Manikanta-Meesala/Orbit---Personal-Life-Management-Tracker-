package com.orbit.common.security;

import com.orbit.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentUserProvider {

    public OrbitUserPrincipal getPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof OrbitUserPrincipal principal)) {
            throw new UnauthorizedException("UNAUTHENTICATED", "Authentication is required.");
        }
        return principal;
    }

    public UUID getUserId() {
        return getPrincipal().userId();
    }
}

