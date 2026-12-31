package com.orbit.activities;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public final class ActivityDtos {
    private ActivityDtos() {}

    public record ActivityCategoryRequest(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 24) String color,
            @Size(max = 40) String icon
    ) {}

    public record ActivityCategoryResponse(
            UUID id,
            String name,
            String color,
            String icon
    ) {}

    public record RecurringRuleRequest(
            @NotBlank
            @Pattern(regexp = "DAILY|WEEKLY|MONTHLY|CUSTOM")
            String frequency,

            @Min(1) @Max(365)
            Integer intervalValue,

            @Size(max = 64)
            String daysOfWeek,

            @NotNull
            LocalDate startDate,

            LocalDate endDate,
            Boolean active
    ) {}

    public record RecurringRuleResponse(
            UUID id,
            String frequency,
            int intervalValue,
            String daysOfWeek,
            LocalDate startDate,
            LocalDate endDate,
            boolean active
    ) {}

    public record ActivityRequest(
            @NotBlank(message = "Activity name is required.")
            @Size(min = 1, max = 160)
            String name,

            String description,
            UUID lifeAreaId,
            UUID categoryId,
            UUID goalId,
            UUID recurringRuleId,
            LocalDate scheduledDate,
            LocalTime startTime,
            LocalTime endTime,

            @Min(1) @Max(1440)
            Integer estimatedMinutes,

            @Min(0) @Max(1440)
            Integer actualMinutes,

            @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL")
            String priority,

            @Pattern(regexp = "SIMPLE|DURATION|COUNT|REPETITION|WEIGHT_MEASUREMENT|TOPIC_PROGRESS|CUSTOM")
            String trackingType,

            Double targetValue,
            Double achievedValue,
            @Size(max = 40) String targetUnit,
            String customConfigJson,

            @Pattern(regexp = "PENDING|IN_PROGRESS|PARTIAL|COMPLETED|SKIPPED")
            String status,

            String notes
    ) {}

    public record ActivityStatusRequest(
            @NotBlank
            @Pattern(regexp = "PENDING|IN_PROGRESS|PARTIAL|COMPLETED|SKIPPED")
            String status,
            Integer actualMinutes,
            Double achievedValue,
            String notes
    ) {}

    public record ActivityResponse(
            UUID id,
            UUID lifeAreaId,
            UUID categoryId,
            UUID goalId,
            UUID recurringRuleId,
            String name,
            String description,
            LocalDate scheduledDate,
            LocalTime startTime,
            LocalTime endTime,
            int estimatedMinutes,
            int actualMinutes,
            String priority,
            String trackingType,
            Double targetValue,
            Double achievedValue,
            String targetUnit,
            String customConfigJson,
            String status,
            Instant completedAt,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {}
}

