package com.orbit.user;

import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UserService {

    public static final List<String> DEFAULT_MODULES = List.of(
            "life_areas",
            "goals",
            "roadmaps",
            "activities",
            "timetable",
            "calendar",
            "fitness",
            "sleep",
            "habits",
            "wellness",
            "spiritual",
            "english_reading",
            "revision",
            "analytics"
    );

    public static final String DEFAULT_DASHBOARD_LAYOUT = """
            [
              {"id":"today_schedule","visible":true,"order":0},
              {"id":"daily_progress","visible":true,"order":1},
              {"id":"planned_vs_actual","visible":true,"order":2},
              {"id":"next_activity","visible":true,"order":3},
              {"id":"active_roadmaps","visible":true,"order":4},
              {"id":"habits_summary","visible":true,"order":5},
              {"id":"fitness_summary","visible":true,"order":6},
              {"id":"sleep_summary","visible":true,"order":7},
              {"id":"upcoming_deadlines","visible":true,"order":8},
              {"id":"daily_goals","visible":true,"order":9},
              {"id":"weekly_consistency","visible":true,"order":10},
              {"id":"reminders","visible":true,"order":11}
            ]
            """.strip();

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final UserModuleRepository moduleRepository;
    private final DashboardLayoutRepository layoutRepository;

    public UserService(
            UserRepository userRepository,
            UserPreferencesRepository preferencesRepository,
            UserModuleRepository moduleRepository,
            DashboardLayoutRepository layoutRepository
    ) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.moduleRepository = moduleRepository;
        this.layoutRepository = layoutRepository;
    }

    @Transactional
    public void initializeDefaults(UUID userId, String requestedTimezone) {
        UserPreferences prefs = new UserPreferences();
        prefs.setUserId(userId);
        prefs.setTimezone(validateTimezoneOrDefault(requestedTimezone));
        preferencesRepository.save(prefs);

        for (String moduleKey : DEFAULT_MODULES) {
            UserModule module = new UserModule();
            module.setUserId(userId);
            module.setModuleKey(moduleKey);
            module.setEnabled(true);
            moduleRepository.save(module);
        }

        DashboardLayout layout = new DashboardLayout();
        layout.setUserId(userId);
        layout.setLayoutJson(DEFAULT_DASHBOARD_LAYOUT);
        layoutRepository.save(layout);
    }

    @Transactional(readOnly = true)
    public UserDtos.ProfileResponse getProfile(UUID userId) {
        User user = getActiveUser(userId);
        UserPreferences prefs = getOrThrowPreferences(userId);
        List<UserDtos.ModuleResponse> modules = moduleRepository.findByUserIdOrderByModuleKeyAsc(userId)
                .stream()
                .map(m -> new UserDtos.ModuleResponse(m.getModuleKey(), m.isEnabled()))
                .toList();

        return new UserDtos.ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getCreatedAt(),
                toPreferencesResponse(prefs),
                modules
        );
    }

    @Transactional
    public UserDtos.ProfileResponse updateProfile(UUID userId, UserDtos.UpdateProfileRequest request) {
        User user = getActiveUser(userId);
        user.setFullName(request.fullName().trim());
        userRepository.save(user);
        return getProfile(userId);
    }

    @Transactional(readOnly = true)
    public UserDtos.PreferencesResponse getPreferences(UUID userId) {
        return toPreferencesResponse(getOrThrowPreferences(userId));
    }

    @Transactional
    public UserDtos.PreferencesResponse updatePreferences(UUID userId, UserDtos.UpdatePreferencesRequest request) {
        if (!isValidTimezone(request.timezone())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIMEZONE", "Unrecognized IANA timezone ID.");
        }
        UserPreferences prefs = getOrThrowPreferences(userId);
        prefs.setTimezone(request.timezone());
        prefs.setDateFormat(request.dateFormat().trim());
        prefs.setClockFormat(request.clockFormat());
        prefs.setThemeMode(request.themeMode());
        prefs.setAccentColor(request.accentColor().trim());
        prefs.setDefaultStudyMinutes(request.defaultStudyMinutes());
        prefs.setDefaultBreakMinutes(request.defaultBreakMinutes());
        if (request.dailyStartTime() != null) {
            prefs.setDailyStartTime(request.dailyStartTime());
        }
        if (request.dailyEndTime() != null) {
            prefs.setDailyEndTime(request.dailyEndTime());
        }
        if (request.weeklyRestDays() != null) {
            prefs.setWeeklyRestDays(request.weeklyRestDays().trim());
        }
        prefs.setNotificationsEnabled(request.notificationsEnabled());
        prefs.setAiProcessingConsent(request.aiProcessingConsent());
        preferencesRepository.save(prefs);
        return toPreferencesResponse(prefs);
    }

    @Transactional(readOnly = true)
    public List<UserDtos.ModuleResponse> getModules(UUID userId) {
        return moduleRepository.findByUserIdOrderByModuleKeyAsc(userId)
                .stream()
                .map(m -> new UserDtos.ModuleResponse(m.getModuleKey(), m.isEnabled()))
                .toList();
    }

    @Transactional
    public List<UserDtos.ModuleResponse> updateModules(UUID userId, UserDtos.UpdateModulesRequest request) {
        Map<String, Boolean> updates = request.modules();
        if (updates != null) {
            updates.forEach((key, enabled) -> {
                if (DEFAULT_MODULES.contains(key) && enabled != null) {
                    UserModule module = moduleRepository.findByUserIdAndModuleKey(userId, key)
                            .orElseGet(() -> {
                                UserModule created = new UserModule();
                                created.setUserId(userId);
                                created.setModuleKey(key);
                                return created;
                            });
                    module.setEnabled(enabled);
                    moduleRepository.save(module);
                }
            });
        }
        return getModules(userId);
    }

    @Transactional(readOnly = true)
    public UserDtos.DashboardLayoutResponse getDashboardLayout(UUID userId) {
        String json = layoutRepository.findByUserId(userId)
                .map(DashboardLayout::getLayoutJson)
                .orElse(DEFAULT_DASHBOARD_LAYOUT);
        return new UserDtos.DashboardLayoutResponse(json);
    }

    @Transactional
    public UserDtos.DashboardLayoutResponse updateDashboardLayout(UUID userId, UserDtos.UpdateDashboardLayoutRequest request) {
        DashboardLayout layout = layoutRepository.findByUserId(userId)
                .orElseGet(() -> {
                    DashboardLayout created = new DashboardLayout();
                    created.setUserId(userId);
                    return created;
                });
        layout.setLayoutJson(request.layoutJson());
        layoutRepository.save(layout);
        return new UserDtos.DashboardLayoutResponse(layout.getLayoutJson());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportUserData(UUID userId) {
        UserDtos.ProfileResponse profile = getProfile(userId);
        UserDtos.DashboardLayoutResponse layout = getDashboardLayout(userId);
        return Map.of(
                "exportedAt", Instant.now(),
                "schemaVersion", "1.0",
                "profile", profile,
                "dashboardLayout", layout.layoutJson()
        );
    }

    @Transactional
    public void softDeleteAccount(UUID userId) {
        User user = getActiveUser(userId);
        user.setActive(false);
        user.setDeletedAt(Instant.now());
        user.setEmail("deleted_" + user.getId() + "@deleted.local");
        userRepository.save(user);
    }

    public User getActiveUser(UUID userId) {
        return userRepository.findByIdAndDeletedAtIsNull(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    private UserPreferences getOrThrowPreferences(UUID userId) {
        return preferencesRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User preferences not found."));
    }

    private UserDtos.PreferencesResponse toPreferencesResponse(UserPreferences prefs) {
        return new UserDtos.PreferencesResponse(
                prefs.getTimezone(),
                prefs.getDateFormat(),
                prefs.getClockFormat(),
                prefs.getThemeMode(),
                prefs.getAccentColor(),
                prefs.getDefaultStudyMinutes(),
                prefs.getDefaultBreakMinutes(),
                prefs.getDailyStartTime(),
                prefs.getDailyEndTime(),
                prefs.getWeeklyRestDays(),
                prefs.isNotificationsEnabled(),
                prefs.isAiProcessingConsent()
        );
    }

    private String validateTimezoneOrDefault(String tz) {
        if (tz != null && !tz.isBlank() && isValidTimezone(tz.trim())) {
            return tz.trim();
        }
        return "Asia/Kolkata";
    }

    private boolean isValidTimezone(String tz) {
        try {
            ZoneId.of(tz);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}

