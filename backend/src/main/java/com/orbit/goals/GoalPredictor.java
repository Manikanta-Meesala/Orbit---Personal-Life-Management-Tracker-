package com.orbit.goals;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Pure deterministic goal pace and deadline predictor.
 */
public final class GoalPredictor {
    private GoalPredictor() {}

    public static GoalDtos.GoalPredictionResponse predict(Goal goal, LocalDate today) {
        int progress = Math.max(0, Math.min(100, goal.getProgressPercent()));

        if ("COMPLETED".equals(goal.getStatus()) || progress >= 100) {
            return new GoalDtos.GoalPredictionResponse(
                    goal.getId(),
                    "COMPLETED",
                    100,
                    goal.getTargetDate() != null ? ChronoUnit.DAYS.between(today, goal.getTargetDate()) : null,
                    0.0,
                    today,
                    "Goal completed."
            );
        }

        if (goal.getTargetDate() == null) {
            return new GoalDtos.GoalPredictionResponse(
                    goal.getId(),
                    "NO_DEADLINE",
                    progress,
                    null,
                    null,
                    null,
                    "Add a target date to enable deadline predictions."
            );
        }

        long daysRemaining = ChronoUnit.DAYS.between(today, goal.getTargetDate());
        int remainingPct = 100 - progress;

        if (daysRemaining < 0) {
            return new GoalDtos.GoalPredictionResponse(
                    goal.getId(),
                    "OVERDUE",
                    progress,
                    daysRemaining,
                    null,
                    null,
                    "Target date passed " + Math.abs(daysRemaining) + " day(s) ago with " + remainingPct + "% remaining."
            );
        }

        long effectiveDaysLeft = Math.max(1, daysRemaining);
        double requiredDailyPct = Math.round((remainingPct / (double) effectiveDaysLeft) * 10.0) / 10.0;

        LocalDate start = goal.getStartDate() != null ? goal.getStartDate() : today;
        long daysElapsed = Math.max(1, ChronoUnit.DAYS.between(start, today));
        LocalDate projected = null;
        String assessment;
        String message;

        if (progress > 0 && !start.isAfter(today)) {
            double actualPacePerDay = progress / (double) daysElapsed;
            long daysToFinish = (long) Math.ceil(remainingPct / actualPacePerDay);
            projected = today.plusDays(daysToFinish);

            if (!projected.isAfter(goal.getTargetDate())) {
                assessment = "ON_TRACK";
                message = "At your current pace (" + round1(actualPacePerDay) + "%/day), projected to finish by " + projected + ".";
            } else {
                assessment = "AT_RISK";
                message = "Current pace (" + round1(actualPacePerDay) + "%/day) needs " + requiredDailyPct + "%/day to hit " + goal.getTargetDate() + ".";
            }
        } else {
            assessment = daysRemaining <= 3 ? "AT_RISK" : "ON_TRACK";
            message = "Need " + requiredDailyPct + "% progress/day over the next " + effectiveDaysLeft + " day(s).";
        }

        return new GoalDtos.GoalPredictionResponse(
                goal.getId(),
                assessment,
                progress,
                daysRemaining,
                requiredDailyPct,
                projected,
                message
        );
    }

    private static double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}

