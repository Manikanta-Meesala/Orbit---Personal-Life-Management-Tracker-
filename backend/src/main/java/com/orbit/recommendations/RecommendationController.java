package com.orbit.recommendations;

import com.orbit.activities.Activity;
import com.orbit.activities.ActivityRepository;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import com.orbit.goals.Goal;
import com.orbit.goals.GoalPredictor;
import com.orbit.goals.GoalRepository;
import com.orbit.revision.RevisionRecord;
import com.orbit.revision.RevisionRecordRepository;
import com.orbit.roadmaps.Roadmap;
import com.orbit.roadmaps.RoadmapRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Deterministic rule-based Smart Recommendation Engine.
 * Zero paid AI APIs required; NEVER modifies schedules without explicit user acceptance.
 */
@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    private final RecommendationRepository recRepo;
    private final RevisionRecordRepository revisionRepo;
    private final GoalRepository goalRepo;
    private final RoadmapRepository roadmapRepo;
    private final ActivityRepository activityRepo;
    private final CurrentUserProvider currentUserProvider;

    public RecommendationController(
            RecommendationRepository recRepo,
            RevisionRecordRepository revisionRepo,
            GoalRepository goalRepo,
            RoadmapRepository roadmapRepo,
            ActivityRepository activityRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.recRepo = recRepo;
        this.revisionRepo = revisionRepo;
        this.goalRepo = goalRepo;
        this.roadmapRepo = roadmapRepo;
        this.activityRepo = activityRepo;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<Recommendation> list(@RequestParam(required = false) String status) {
        UUID userId = currentUserProvider.getUserId();
        return (status != null && !status.isBlank())
                ? recRepo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status)
                : recRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @PostMapping("/refresh")
    @Transactional
    public List<Recommendation> refresh() {
        UUID userId = currentUserProvider.getUserId();
        LocalDate today = LocalDate.now();

        // Clear stale PENDING recommendations before re-evaluating real DB state
        recRepo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, "PENDING")
                .forEach(recRepo::delete);

        List<Recommendation> created = new ArrayList<>();

        // Rule 1: Due spaced-repetition revisions
        List<RevisionRecord> dueRevisions = revisionRepo
                .findByUserIdAndNextReviewDateLessThanEqualOrderByNextReviewDateAsc(userId, today);
        if (!dueRevisions.isEmpty()) {
            created.add(build(userId, "REVISION_DUE",
                    "Complete " + dueRevisions.size() + " due revision session(s)",
                    "Spaced repetition review date reached on or before " + today + ".",
                    "HIGH", "Morning focus block", dueRevisions.size() * 20, "REVISION", dueRevisions.get(0).getTopicId()));
        }

        // Rule 2: Goals at risk or overdue
        for (Goal g : goalRepo.findByUserIdAndStatusAndDeletedAtIsNullOrderByTargetDateAsc(userId, "ACTIVE")) {
            var pred = GoalPredictor.predict(g, today);
            if ("OVERDUE".equals(pred.assessment()) || "AT_RISK".equals(pred.assessment())) {
                created.add(build(userId, "GOAL_RISK",
                        "Prioritize goal: " + g.getTitle(),
                        pred.message(),
                        "OVERDUE".equals(pred.assessment()) ? "CRITICAL" : "HIGH",
                        "Next open study slot", 60, "GOAL", g.getId()));
            }
        }

        // Rule 3: Inactive roadmaps (0% progress while ACTIVE)
        for (Roadmap r : roadmapRepo.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)) {
            if ("ACTIVE".equals(r.getStatus()) && r.getProgressPercent() == 0) {
                created.add(build(userId, "INACTIVE_ROADMAP",
                        "Start first topic in \"" + r.getName() + "\"",
                        "This roadmap is active with 0% progress recorded.",
                        "MEDIUM", "Tomorrow morning", 45, "ROADMAP", r.getId()));
            }
        }

        // Rule 4: Overloaded day detection (> 8 hours planned today)
        List<Activity> todayActivities = activityRepo
                .findByUserIdAndScheduledDateAndDeletedAtIsNullOrderByStartTimeAscCreatedAtAsc(userId, today);
        int plannedToday = todayActivities.stream()
                .filter(a -> !"COMPLETED".equals(a.getStatus()) && !"SKIPPED".equals(a.getStatus()))
                .mapToInt(Activity::getEstimatedMinutes).sum();
        if (plannedToday > 480) {
            created.add(build(userId, "OVERLOADED_DAY",
                    "Move flexible tasks to lighten today's load",
                    plannedToday + " minutes remain planned today (over 8 hours).",
                    "HIGH", "Review Today page", 15, "ACTIVITY", null));
        }

        return recRepo.saveAll(created);
    }

    @PostMapping("/{id}/accept")
    @Transactional
    public Recommendation accept(@PathVariable UUID id) {
        Recommendation r = findOwned(currentUserProvider.getUserId(), id);
        r.setStatus("ACCEPTED");
        return recRepo.save(r);
    }

    @PostMapping("/{id}/reject")
    @Transactional
    public Recommendation reject(@PathVariable UUID id) {
        Recommendation r = findOwned(currentUserProvider.getUserId(), id);
        r.setStatus("REJECTED");
        return recRepo.save(r);
    }

    private Recommendation findOwned(UUID userId, UUID id) {
        return recRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recommendation not found."));
    }

    private Recommendation build(
            UUID userId, String category, String action, String reason,
            String priority, String suggestedTime, int estMinutes, String sourceType, UUID sourceId
    ) {
        Recommendation r = new Recommendation();
        r.setUserId(userId);
        r.setCategory(category);
        r.setSuggestedAction(action);
        r.setReason(reason);
        r.setPriority(priority);
        r.setSuggestedTime(suggestedTime);
        r.setEstimatedMinutes(estMinutes);
        r.setStatus("PENDING");
        r.setSourceEntityType(sourceType);
        r.setSourceEntityId(sourceId);
        return r;
    }
}

