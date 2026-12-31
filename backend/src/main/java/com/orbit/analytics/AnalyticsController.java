package com.orbit.analytics;

import com.orbit.activities.Activity;
import com.orbit.activities.ActivityRepository;
import com.orbit.common.security.CurrentUserProvider;
import com.orbit.fitness.WorkoutSession;
import com.orbit.fitness.WorkoutSessionRepository;
import com.orbit.goals.GoalRepository;
import com.orbit.habits.HabitDtos;
import com.orbit.habits.HabitService;
import com.orbit.roadmaps.RoadmapRepository;
import com.orbit.sleep.SleepRecord;
import com.orbit.sleep.SleepRecordRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Real database-backed analytics and report exporter (zero fabricated metrics).
 */
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final ActivityRepository activityRepo;
    private final WorkoutSessionRepository workoutRepo;
    private final SleepRecordRepository sleepRepo;
    private final HabitService habitService;
    private final GoalRepository goalRepo;
    private final RoadmapRepository roadmapRepo;
    private final CurrentUserProvider currentUserProvider;

    public AnalyticsController(
            ActivityRepository activityRepo,
            WorkoutSessionRepository workoutRepo,
            SleepRecordRepository sleepRepo,
            HabitService habitService,
            GoalRepository goalRepo,
            RoadmapRepository roadmapRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.activityRepo = activityRepo;
        this.workoutRepo = workoutRepo;
        this.sleepRepo = sleepRepo;
        this.habitService = habitService;
        this.goalRepo = goalRepo;
        this.roadmapRepo = roadmapRepo;
        this.currentUserProvider = currentUserProvider;
    }

    public record DailyPoint(
            LocalDate date,
            int plannedActivities,
            int completedActivities,
            int plannedMinutes,
            int actualMinutes,
            int workoutMinutes,
            Double sleepHours,
            int habitsCompleted,
            int habitsTotal
    ) {}

    public record PeriodReportResponse(
            String periodType,
            LocalDate fromDate,
            LocalDate toDate,
            int totalPlannedActivities,
            int totalCompletedActivities,
            int totalPlannedMinutes,
            int totalActualMinutes,
            int totalWorkoutMinutes,
            Double averageSleepHours,
            int activeGoals,
            int completedGoals,
            int activeRoadmaps,
            List<DailyPoint> dailySeries
    ) {}

    @GetMapping("/daily")
    public DailyPoint daily(@RequestParam(required = false) LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        return computeDay(currentUserProvider.getUserId(), d);
    }

    @GetMapping("/weekly")
    public PeriodReportResponse weekly(@RequestParam(required = false) LocalDate start) {
        LocalDate from = start != null ? start : LocalDate.now().minusDays(6);
        return buildReport(currentUserProvider.getUserId(), "WEEKLY", from, from.plusDays(6));
    }

    @GetMapping("/monthly")
    public PeriodReportResponse monthly(@RequestParam(required = false) String month) {
        YearMonth ym = (month != null && !month.isBlank()) ? YearMonth.parse(month) : YearMonth.now();
        return buildReport(currentUserProvider.getUserId(), "MONTHLY", ym.atDay(1), ym.atEndOfMonth());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to
    ) {
        UUID userId = currentUserProvider.getUserId();
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);
        PeriodReportResponse report = buildReport(userId, "EXPORT", start, end);

        StringBuilder csv = new StringBuilder();
        csv.append("date,planned_activities,completed_activities,planned_minutes,actual_minutes,workout_minutes,sleep_hours,habits_completed,habits_total\n");
        for (DailyPoint p : report.dailySeries()) {
            csv.append(p.date()).append(',')
                    .append(p.plannedActivities()).append(',')
                    .append(p.completedActivities()).append(',')
                    .append(p.plannedMinutes()).append(',')
                    .append(p.actualMinutes()).append(',')
                    .append(p.workoutMinutes()).append(',')
                    .append(p.sleepHours() != null ? p.sleepHours() : "").append(',')
                    .append(p.habitsCompleted()).append(',')
                    .append(p.habitsTotal()).append('\n');
        }

        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"orbit-report-" + start + "-to-" + end + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }

    private PeriodReportResponse buildReport(UUID userId, String type, LocalDate from, LocalDate to) {
        List<DailyPoint> series = new ArrayList<>();
        int tPlannedAct = 0, tCompletedAct = 0, tPlannedMin = 0, tActualMin = 0, tWorkoutMin = 0;
        double sleepSum = 0;
        int sleepCount = 0;

        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            DailyPoint p = computeDay(userId, d);
            series.add(p);
            tPlannedAct += p.plannedActivities();
            tCompletedAct += p.completedActivities();
            tPlannedMin += p.plannedMinutes();
            tActualMin += p.actualMinutes();
            tWorkoutMin += p.workoutMinutes();
            if (p.sleepHours() != null) {
                sleepSum += p.sleepHours();
                sleepCount++;
            }
        }

        Double avgSleep = sleepCount == 0 ? null : Math.round((sleepSum / sleepCount) * 10.0) / 10.0;
        int activeGoals = (int) goalRepo.countByUserIdAndStatusAndDeletedAtIsNull(userId, "ACTIVE");
        int completedGoals = (int) goalRepo.countByUserIdAndStatusAndDeletedAtIsNull(userId, "COMPLETED");
        int activeRoadmaps = (int) roadmapRepo.countByUserIdAndStatusAndDeletedAtIsNull(userId, "ACTIVE");

        return new PeriodReportResponse(
                type, from, to, tPlannedAct, tCompletedAct, tPlannedMin, tActualMin,
                tWorkoutMin, avgSleep, activeGoals, completedGoals, activeRoadmaps, series
        );
    }

    private DailyPoint computeDay(UUID userId, LocalDate date) {
        List<Activity> acts = activityRepo
                .findByUserIdAndScheduledDateAndDeletedAtIsNullOrderByStartTimeAscCreatedAtAsc(userId, date);
        int completed = (int) acts.stream().filter(a -> "COMPLETED".equals(a.getStatus())).count();
        int plannedMin = acts.stream().mapToInt(Activity::getEstimatedMinutes).sum();
        int actualMin = acts.stream().mapToInt(Activity::getActualMinutes).sum();

        int workoutMin = workoutRepo.findByUserIdAndWorkoutDateAndDeletedAtIsNull(userId, date)
                .stream().mapToInt(WorkoutSession::getDurationMinutes).sum();

        Double sleepHours = sleepRepo.findFirstByUserIdAndSleepDateAndDeletedAtIsNull(userId, date)
                .map(s -> Math.round((s.getDurationMinutes() / 60.0) * 10.0) / 10.0)
                .orElse(null);

        List<HabitDtos.HabitResponse> habits = habitService.list(userId, false, date);
        int habitsDone = (int) habits.stream()
                .filter(h -> h.todayLog() != null && "COMPLETED".equals(h.todayLog().status()))
                .count();

        return new DailyPoint(date, acts.size(), completed, plannedMin, actualMin, workoutMin, sleepHours, habitsDone, habits.size());
    }
}

