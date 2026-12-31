package com.orbit.user;

import com.orbit.auth.RefreshTokenRepository;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CurrentUserProvider currentUserProvider;

    public UserController(
            UserService userService,
            RefreshTokenRepository refreshTokenRepository,
            CurrentUserProvider currentUserProvider
    ) {
        this.userService = userService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/profile")
    public UserDtos.ProfileResponse getProfile() {
        return userService.getProfile(currentUserProvider.getUserId());
    }

    @PutMapping("/profile")
    public UserDtos.ProfileResponse updateProfile(@Valid @RequestBody UserDtos.UpdateProfileRequest request) {
        return userService.updateProfile(currentUserProvider.getUserId(), request);
    }

    @GetMapping("/preferences")
    public UserDtos.PreferencesResponse getPreferences() {
        return userService.getPreferences(currentUserProvider.getUserId());
    }

    @PutMapping("/preferences")
    public UserDtos.PreferencesResponse updatePreferences(@Valid @RequestBody UserDtos.UpdatePreferencesRequest request) {
        return userService.updatePreferences(currentUserProvider.getUserId(), request);
    }

    @GetMapping("/modules")
    public List<UserDtos.ModuleResponse> getModules() {
        return userService.getModules(currentUserProvider.getUserId());
    }

    @PutMapping("/modules")
    public List<UserDtos.ModuleResponse> updateModules(@Valid @RequestBody UserDtos.UpdateModulesRequest request) {
        return userService.updateModules(currentUserProvider.getUserId(), request);
    }

    @GetMapping("/dashboard-layout")
    public UserDtos.DashboardLayoutResponse getDashboardLayout() {
        return userService.getDashboardLayout(currentUserProvider.getUserId());
    }

    @PutMapping("/dashboard-layout")
    public UserDtos.DashboardLayoutResponse updateDashboardLayout(
            @Valid @RequestBody UserDtos.UpdateDashboardLayoutRequest request
    ) {
        return userService.updateDashboardLayout(currentUserProvider.getUserId(), request);
    }

    @GetMapping("/export")
    public Map<String, Object> exportData() {
        return userService.exportUserData(currentUserProvider.getUserId());
    }

    @DeleteMapping("/account")
    @Transactional
    public ResponseEntity<Void> deleteAccount() {
        UUID userId = currentUserProvider.getUserId();
        userService.softDeleteAccount(userId);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
        return ResponseEntity.noContent().build();
    }
}

