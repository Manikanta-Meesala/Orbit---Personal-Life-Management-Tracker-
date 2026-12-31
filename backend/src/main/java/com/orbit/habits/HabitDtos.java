package com.orbit.habits;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class HabitDtos {
    private HabitDtos() {}

    public record HabitRequest(
            @NotBlank(message = "Habit name is required.")
            @Size(min = 1, max = 120)
            String name,

            @Size(max = 400)
            String description,

            UUID lifeAreaId,

            @Pattern(regexp = "YES_NO|NUMERICAL|DURATION|WEEKLY_TARGET")
            String habitType,

            @Pattern(regexp = "DAILY|WEEKLY|CUSTOM")
            String frequency,

            Double targetValue,
            @Size(max = 32) String targetUnit,
            @Min(1) @Max(7) Integer weeklyTarget,
            @Size(max = 64) String scheduledDays,
            @Size(max = 64) String restDays,
            LocalTime reminderTime,
            LocalDate startDate,
            Boolean archived
    ) {}

    public record HabitLogRequest(
            @NotNull LocalDate logDate,
            @NotBlank
            @Pattern(regexp = "COMPLETED|SKIPPED|REST|MISSED")
            String status,
            Double value,
            @Size(max = 400) String notes
    ) {}

    public record HabitLogResponse(
            UUID id,
            UUID habitId,
            LocalDate logDate,
            String status,
            double value,
            String notes
    ) {}

    public record HabitResponse(
            UUID id,
            UUID lifeAreaId,
            String name,
            String description,
            String habitType,
            String frequency,
            double targetValue,
            String targetUnit,
            int weeklyTarget,
            String scheduledDays,
            String restDays,
            LocalTime reminderTime,
            LocalDate startDate,
            boolean archived,
            int currentStreak,
            int longestStreak,
            double consistency30DayPct,
            HabitLogResponse todayLog,
            List<HabitLogResponse> recent7Days,
            Instant createdAt,
            Instant updatedAt
    ) {}
}

