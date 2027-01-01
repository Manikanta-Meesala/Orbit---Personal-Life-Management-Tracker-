package com.orbit.auth;

import com.orbit.common.config.OrbitProperties;
import com.orbit.common.exception.ConflictException;
import com.orbit.common.exception.UnauthorizedException;
import com.orbit.common.security.JwtService;
import com.orbit.lifeareas.LifeAreaService;
import com.orbit.user.User;
import com.orbit.user.UserRepository;
import com.orbit.user.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;
    private final LifeAreaService lifeAreaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OrbitProperties orbitProperties;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            UserService userService,
            LifeAreaService lifeAreaService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            OrbitProperties orbitProperties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userService = userService;
        this.lifeAreaService = lifeAreaService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.orbitProperties = orbitProperties;
    }

    public record AuthResult(AuthDtos.AuthResponse response, String rawRefreshToken) {}

    @Transactional
    public AuthResult register(AuthDtos.RegisterRequest request, String userAgent) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailAndDeletedAtIsNull(normalizedEmail)) {
            throw new ConflictException("EMAIL_EXISTS", "An account with this email already exists.");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("USER");
        user.setActive(true);
        user = userRepository.save(user);

        userService.initializeDefaults(user.getId(), request.timezone());
        lifeAreaService.seedDefaultsForUser(user.getId());
        return issueTokens(user, userAgent);
    }

    @Transactional
    public AuthResult login(AuthDtos.LoginRequest request, String userAgent) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmailAndDeletedAtIsNull(normalizedEmail)
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password.");
        }

        // Smoothly migrate legacy BCrypt cost-12 hashes to cost-10 for ~4x faster future logins.
        String currentHash = user.getPasswordHash();
        if (currentHash != null && (currentHash.startsWith("$2a$12$") || currentHash.startsWith("$2b$12$"))) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            userRepository.save(user);
        }

        return issueTokens(user, userAgent);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult refresh(String rawRefreshToken, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("MISSING_REFRESH_TOKEN", "Refresh token is missing.");
        }

        String hash = hashToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Invalid refresh token."));

        Instant now = Instant.now();
        if (existing.getRevokedAt() != null) {
            // Token reuse detected: revoke all active refresh tokens for this user.
            refreshTokenRepository.revokeAllForUser(existing.getUserId(), now);
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Session revoked for security. Please sign in again.");
        }
        if (!existing.getExpiresAt().isAfter(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Session expired. Please sign in again.");
        }

        User user = userService.getActiveUser(existing.getUserId());

        String nextRawToken = generateOpaqueToken();
        RefreshToken replacement = createRefreshTokenEntity(user.getId(), nextRawToken, userAgent, now);
        replacement = refreshTokenRepository.save(replacement);

        existing.setRevokedAt(now);
        existing.setReplacedBy(replacement.getId());
        refreshTokenRepository.save(existing);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResult(buildAuthResponse(user, accessToken), nextRawToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hashToken(rawRefreshToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public void changePassword(UUID userId, AuthDtos.ChangePasswordRequest request) {
        User user = userService.getActiveUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_PASSWORD", "Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserSummary getCurrentUserSummary(UUID userId) {
        User user = userService.getActiveUser(userId);
        return new AuthDtos.UserSummary(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.getCreatedAt());
    }

    private AuthResult issueTokens(User user, String userAgent) {
        Instant now = Instant.now();
        String rawRefreshToken = generateOpaqueToken();
        RefreshToken refreshToken = createRefreshTokenEntity(user.getId(), rawRefreshToken, userAgent, now);
        refreshTokenRepository.save(refreshToken);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResult(buildAuthResponse(user, accessToken), rawRefreshToken);
    }

    private RefreshToken createRefreshTokenEntity(UUID userId, String rawToken, String userAgent, Instant now) {
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setTokenHash(hashToken(rawToken));
        token.setExpiresAt(now.plus(orbitProperties.jwt().refreshExpirationDays(), ChronoUnit.DAYS));
        if (userAgent != null) {
            token.setUserAgent(userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        }
        return token;
    }

    private AuthDtos.AuthResponse buildAuthResponse(User user, String accessToken) {
        return new AuthDtos.AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                new AuthDtos.UserSummary(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.getCreatedAt())
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}

