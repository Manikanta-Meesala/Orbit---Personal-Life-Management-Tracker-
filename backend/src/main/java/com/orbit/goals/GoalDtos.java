package com.orbit.goals;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class GoalDtos {
    private GoalDtos() {}

    public record GoalRequest(
            @NotBlank(message = "Title is required.")
            @Size(min = 1, max = 160)
            String title,

            String description,
            UUID lifeAreaId,

            @Pattern(regexp = "DAILY|WEEKLY|MONTHLY|YEARLY|LONG_TERM",
                    message = "Horizon must be DAILY, WEEKLY, MONTHLY, YEARLY, or LONG_TERM.")
            String horizon,

            @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL",
                    message = "Priority must be LOW, MEDIUM, HIGH, or CRITICAL.")
            String priority,

            @Pattern(regexp = "ACTIVE|PAUSED|COMPLETED|ARCHIVED",
                    message = "Status must be ACTIVE, PAUSED, COMPLETED, or ARCHIVED.")
            String status,

            LocalDate startDate,
            LocalDate targetDate,
            Double targetValue,
            Double currentValue,
            @Size(max = 40)
            String targetUnit,
            @Min(0) @Max(100)
            Integer progressPercent
    ) {}

    public record MilestoneRequest(
            @NotBlank(message = "Milestone title is required.")
            @Size(min = 1, max = 160)
            String title,

            @Size(max = 400)
            String description,

            LocalDate dueDate,
            Boolean completed,
            Integer sortOrder
    ) {}

    public record MilestoneResponse(
            UUID id,
            UUID goalId,
            String title,
            String description,
            LocalDate dueDate,
            boolean completed,
            Instant completedAt,
            int sortOrder
    ) {}

    public record GoalPredictionResponse(
            UUID goalId,
            String assessment, // COMPLETED, ON_TRACK, AT_RISK, OVERDUE, NO_DEADLINE
            int progressPercent,
            Long daysRemaining,
            Double requiredDailyProgressPct,
            LocalDate projectedCompletionDate,
            String message
    ) {}

    public record GoalResponse(
            UUID id,
            UUID lifeAreaId,
            String title,
            String description,
            String horizon,
            String priority,
            String status,
            LocalDate startDate,
            LocalDate targetDate,
            Double targetValue,
            double currentValue,
            String targetUnit,
            int progressPercent,
            List<MilestoneResponse> milestones,
            GoalPredictionResponse prediction,
            Instant createdAt,
            Instant updatedAt
    ) {}
}

