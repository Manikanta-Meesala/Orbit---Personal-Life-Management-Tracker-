package com.orbit.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class UserDtos {
    private UserDtos() {}

    public record ProfileResponse(
            UUID id,
            String email,
            String fullName,
            String role,
            Instant createdAt,
            PreferencesResponse preferences,
            List<ModuleResponse> modules
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
            String fullName
    ) {}

    public record PreferencesResponse(
            String timezone,
            String dateFormat,
            String clockFormat,
            String themeMode,
            String accentColor,
            int defaultStudyMinutes,
            int defaultBreakMinutes,
            LocalTime dailyStartTime,
            LocalTime dailyEndTime,
            String weeklyRestDays,
            boolean notificationsEnabled,
            boolean aiProcessingConsent
    ) {}

    public record UpdatePreferencesRequest(
            @NotBlank(message = "Timezone is required.")
            @Size(max = 64)
            String timezone,

            @NotBlank(message = "Date format is required.")
            @Size(max = 32)
            String dateFormat,

            @Pattern(regexp = "12H|24H", message = "Clock format must be 12H or 24H.")
            String clockFormat,

            @Pattern(regexp = "LIGHT|DARK|SYSTEM", message = "Theme mode must be LIGHT, DARK, or SYSTEM.")
            String themeMode,

            @NotBlank
            @Size(max = 32)
            String accentColor,

            @Min(10) @Max(240)
            int defaultStudyMinutes,

            @Min(5) @Max(60)
            int defaultBreakMinutes,

            LocalTime dailyStartTime,
            LocalTime dailyEndTime,

            @Size(max = 64)
            String weeklyRestDays,

            boolean notificationsEnabled,
            boolean aiProcessingConsent
    ) {}

    public record ModuleResponse(
            String moduleKey,
            boolean enabled
    ) {}

    public record UpdateModulesRequest(
            Map<String, Boolean> modules
    ) {}

    public record DashboardLayoutResponse(
            String layoutJson
    ) {}

    public record UpdateDashboardLayoutRequest(
            @NotBlank(message = "Layout JSON is required.")
            String layoutJson
    ) {}
}

