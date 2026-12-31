package com.orbit.scheduling;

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

public final class SchedulingDtos {
    private SchedulingDtos() {}

    public record SchedulePreferencesDto(
            @NotNull LocalTime wakeTime,
            @NotNull LocalTime bedTime,
            @Min(15) @Max(240) int maxSessionMinutes,
            @Min(0) @Max(60) int breakMinutes,
            @Pattern(regexp = "BALANCED|DEADLINE_FOCUSED|PRIORITY_FOCUSED|LEARNING_FOCUSED|FITNESS_FOCUSED|CUSTOM")
            String defaultStrategy,
            String weeklyHolidays,
            LocalTime studyWindowStart,
            LocalTime studyWindowEnd,
            LocalTime workoutWindowStart,
            LocalTime workoutWindowEnd,
            double weightPriority,
            double weightDeadline,
            double weightMissed,
            double weightRevision,
            double weightBalance
    ) {}

    public record FixedCommitmentRequest(
            @NotBlank @Size(max = 160) String title,
            @Size(max = 40) String category,
            UUID lifeAreaId,
            @NotBlank @Size(max = 64) String daysOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            Boolean active
    ) {}

    public record FixedCommitmentResponse(
            UUID id, UUID lifeAreaId, String title, String category,
            String daysOfWeek, LocalTime startTime, LocalTime endTime, boolean active
    ) {}

    public record GenerateScheduleRequest(
            @NotNull LocalDate date,
            @Pattern(regexp = "BALANCED|DEADLINE_FOCUSED|PRIORITY_FOCUSED|LEARNING_FOCUSED|FITNESS_FOCUSED|CUSTOM")
            String strategy
    ) {}

    public record ScheduleItemCreateRequest(
            @NotBlank @Size(max = 200) String title,
            UUID activityId,
            UUID topicId,
            UUID lifeAreaId,
            String category,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL") String priority,
            Boolean locked,
            String notes
    ) {}

    public record ScheduleItemUpdateRequest(
            String title,
            LocalTime startTime,
            LocalTime endTime,
            @Pattern(regexp = "PLANNED|IN_PROGRESS|PARTIAL|COMPLETED|SKIPPED") String status,
            Integer actualMinutes,
            Boolean locked,
            String notes
    ) {}

    public record ScheduleItemResponse(
            UUID id,
            UUID dailyScheduleId,
            UUID activityId,
            UUID topicId,
            UUID lifeAreaId,
            String title,
            String category,
            LocalTime startTime,
            LocalTime endTime,
            int plannedMinutes,
            int actualMinutes,
            String priority,
            String status,
            String sourceType,
            String generatedBy,
            boolean locked,
            String reason,
            String notes,
            int sortOrder
    ) {}

    public record ConflictDto(
            String type, // OVERLAP, OVERLOAD, DEPENDENCY_ORDER
            String message,
            UUID itemAId,
            UUID itemBId
    ) {}

    public record OverflowDto(
            String title,
            String sourceType,
            int estimatedMinutes,
            String reason
    ) {}

    public record DailyScheduleResponse(
            UUID id,
            LocalDate scheduleDate,
            String strategy,
            Instant generatedAt,
            int totalPlannedMinutes,
            int totalActualMinutes,
            int completionPercent,
            List<ScheduleItemResponse> items,
            List<ConflictDto> conflicts,
            List<OverflowDto> overflow
    ) {}

    public record RescheduleSuggestionDto(
            UUID sourceItemId,
            String title,
            LocalDate suggestedDate,
            LocalTime suggestedStartTime,
            LocalTime suggestedEndTime,
            int durationMinutes,
            String reason
    ) {}

    public record ApplyRescheduleRequest(
            List<RescheduleSuggestionDto> suggestions
    ) {}
}

