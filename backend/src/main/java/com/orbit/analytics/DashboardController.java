package com.orbit.analytics;

import com.orbit.activities.ActivityDtos;
import com.orbit.activities.ActivityService;
import com.orbit.common.security.CurrentUserProvider;
import com.orbit.fitness.WorkoutSession;
import com.orbit.fitness.WorkoutSessionRepository;
import com.orbit.goals.Goal;
import com.orbit.goals.GoalRepository;
import com.orbit.habits.HabitDtos;
import com.orbit.habits.HabitService;
import com.orbit.roadmaps.RoadmapRepository;
import com.orbit.sleep.SleepRecord;
import com.orbit.sleep.SleepRecordRepository;
import com.orbit.user.UserDtos;
import com.orbit.user.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Real database-backed dashboard summary.
 * Modules not yet built (roadmaps M3, sleep/fitness M5, notifications M7) return genuine zero/null/empty values.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final UserService userService;
    private final ActivityService activityService;
    private final GoalRepository goalRepository;
    private final HabitService habitService;
    private final RoadmapRepository roadmapRepository;
    private final SleepRecordRepository sleepRecordRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final CurrentUserProvider currentUserProvider;

    public DashboardController(
            UserService userService,
            ActivityService activityService,
            GoalRepository goalRepository,
            HabitService habitService,
            RoadmapRepository roadmapRepository,
            SleepRecordRepository sleepRecordRepository,
            WorkoutSessionRepository workoutSessionRepository,
            CurrentUserProvider currentUserProvider
    ) {
        this.userService = userService;
        this.activityService = activityService;
        this.goalRepository = goalRepository;
        this.habitService = habitService;
        this.roadmapRepository = roadmapRepository;
        this.sleepRecordRepository = sleepRecordRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public record DashboardSummaryResponse(
            LocalDate date,
            String timezone,
            Instant serverTimeUtc,
            String fullName,
            int enabledModuleCount,
            int totalModuleCount,
            String layoutJson,
            DailyMetrics metrics,
            List<ActivityDtos.ActivityResponse> todaySchedule,
            List<UpcomingDeadline> upcomingDeadlines,
            List<Object> reminders
    ) {}

    public record DailyMetrics(
            int plannedActivities,
            int completedActivities,
            int plannedMinutes,
            int actualMinutes,
            int activeRoadmaps,
            int activeGoals,
            int completedGoals,
            int habitsTotal,
            int habitsCompleted,
            Double sleepHoursLastNight,
            int workoutMinutesToday
    ) {}

    public record UpcomingDeadline(
            UUID id,
            String title,
            String type,
            LocalDate targetDate,
            int progressPercent,
            String priority
    ) {}

    @GetMapping("/summary")
    public DashboardSummaryResponse getSummary(@RequestParam(required = false) LocalDate date) {
        UUID userId = currentUserProvider.getUserId();
        UserDtos.ProfileResponse profile = userService.getProfile(userId);
        UserDtos.DashboardLayoutResponse layout = userService.getDashboardLayout(userId);

        ZoneId zoneId = ZoneId.of(profile.preferences().timezone());
        LocalDate effectiveDate = date != null ? date : LocalDate.now(zoneId);
        int enabledModules = (int) profile.modules().stream().filter(UserDtos.ModuleResponse::enabled).count();

        List<ActivityDtos.ActivityResponse> todayActivities = activityService.listForDate(userId, effectiveDate);
        int completedActivities = (int) todayActivities.stream()
                .filter(a -> "COMPLETED".equals(a.status()))
                .count();
        int plannedMinutes = todayActivities.stream().mapToInt(ActivityDtos.ActivityResponse::estimatedMinutes).sum();
        int actualMinutes = todayActivities.stream().mapToInt(ActivityDtos.ActivityResponse::actualMinutes).sum();

        int activeGoals = (int) goalRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "ACTIVE");
        int completedGoals = (int) goalRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "COMPLETED");
        int activeRoadmaps = (int) roadmapRepository.countByUserIdAndStatusAndDeletedAtIsNull(userId, "ACTIVE");

        Double sleepHoursLastNight = sleepRecordRepository
                .findFirstByUserIdAndSleepDateAndDeletedAtIsNull(userId, effectiveDate)
                .map(s -> Math.round((s.getDurationMinutes() / 60.0) * 10.0) / 10.0)
                .orElse(null);

        int workoutMinutesToday = workoutSessionRepository
                .findByUserIdAndWorkoutDateAndDeletedAtIsNull(userId, effectiveDate)
                .stream()
                .mapToInt(WorkoutSession::getDurationMinutes)
                .sum();

        List<HabitDtos.HabitResponse> habits = habitService.list(userId, false, effectiveDate);
        int habitsCompleted = (int) habits.stream()
                .filter(h -> h.todayLog() != null && "COMPLETED".equals(h.todayLog().status()))
                .count();

        List<Goal> upcomingGoals = goalRepository
                .findTop5ByUserIdAndStatusAndTargetDateGreaterThanEqualAndDeletedAtIsNullOrderByTargetDateAsc(
                        userId, "ACTIVE", effectiveDate
                );
        List<UpcomingDeadline> deadlines = upcomingGoals.stream()
                .map(g -> new UpcomingDeadline(
                        g.getId(), g.getTitle(), "GOAL", g.getTargetDate(), g.getProgressPercent(), g.getPriority()
                ))
                .toList();

        return new DashboardSummaryResponse(
                effectiveDate,
                profile.preferences().timezone(),
                Instant.now(),
                profile.fullName(),
                enabledModules,
                profile.modules().size(),
                layout.layoutJson(),
                new DailyMetrics(
                        todayActivities.size(),
                        completedActivities,
                        plannedMinutes,
                        actualMinutes,
                        activeRoadmaps,
                        activeGoals,
                        completedGoals,
                        habits.size(),
                        habitsCompleted,
                        sleepHoursLastNight,
                        workoutMinutesToday
                ),
                todayActivities,
                deadlines,
                List.of()
        );
    }
}
