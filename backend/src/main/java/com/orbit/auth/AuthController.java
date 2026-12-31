package com.orbit.auth;

import com.orbit.common.config.OrbitProperties;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Arrays;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserProvider currentUserProvider;
    private final OrbitProperties orbitProperties;

    public AuthController(
            AuthService authService,
            CurrentUserProvider currentUserProvider,
            OrbitProperties orbitProperties
    ) {
        this.authService = authService;
        this.currentUserProvider = currentUserProvider;
        this.orbitProperties = orbitProperties;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(
            @Valid @RequestBody AuthDtos.RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthService.AuthResult result = authService.register(request, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(result.rawRefreshToken()).toString())
                .body(result.response());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthService.AuthResult result = authService.login(request, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(result.rawRefreshToken()).toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDtos.AuthResponse> refresh(HttpServletRequest httpRequest) {
        String rawToken = extractRefreshCookie(httpRequest);
        AuthService.AuthResult result = authService.refresh(rawToken, httpRequest.getHeader(HttpHeaders.USER_AGENT));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, buildRefreshCookie(result.rawRefreshToken()).toString())
                .body(result.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        String rawToken = extractRefreshCookie(httpRequest);
        authService.logout(rawToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .build();
    }

    @GetMapping("/me")
    public AuthDtos.UserSummary me() {
        return authService.getCurrentUserSummary(currentUserProvider.getUserId());
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        authService.changePassword(currentUserProvider.getUserId(), request);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .build();
    }

    private ResponseCookie buildRefreshCookie(String rawToken) {
        OrbitProperties.Cookie cookieCfg = orbitProperties.cookie();
        return ResponseCookie.from(cookieCfg.refreshName(), rawToken)
                .httpOnly(true)
                .secure(cookieCfg.secure())
                .sameSite(cookieCfg.sameSite())
                .path(cookieCfg.refreshPath())
                .maxAge(Duration.ofDays(orbitProperties.jwt().refreshExpirationDays()))
                .build();
    }

    private ResponseCookie clearRefreshCookie() {
        OrbitProperties.Cookie cookieCfg = orbitProperties.cookie();
        return ResponseCookie.from(cookieCfg.refreshName(), "")
                .httpOnly(true)
                .secure(cookieCfg.secure())
                .sameSite(cookieCfg.sameSite())
                .path(cookieCfg.refreshPath())
                .maxAge(Duration.ZERO)
                .build();
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = orbitProperties.cookie().refreshName();
        return Arrays.stream(cookies)
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}

