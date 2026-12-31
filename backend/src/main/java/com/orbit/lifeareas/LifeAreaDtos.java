package com.orbit.lifeareas;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class LifeAreaDtos {
    private LifeAreaDtos() {}

    public record LifeAreaRequest(
            @NotBlank(message = "Name is required.")
            @Size(min = 1, max = 80)
            String name,

            @Size(max = 400)
            String description,

            @Size(max = 40)
            String icon,

            @Size(max = 24)
            String color,

            @Min(1) @Max(5)
            Integer priority,

            Integer sortOrder,
            Boolean archived
    ) {}

    public record LifeAreaResponse(
            UUID id,
            String name,
            String description,
            String icon,
            String color,
            int priority,
            int sortOrder,
            boolean isDefault,
            boolean archived,
            long goalsCount,
            long activitiesCount,
            long completedActivitiesCount,
            long habitsCount,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record LifeAreaAnalyticsResponse(
            UUID lifeAreaId,
            String name,
            long totalGoals,
            long completedGoals,
            long totalActivities,
            long completedActivities,
            int totalEstimatedMinutes,
            int totalActualMinutes,
            long activeHabits
    ) {}
}

