package com.orbit.roadmaps;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RoadmapDtos {
    private RoadmapDtos() {}

    public record RoadmapRequest(
            @NotBlank @Size(max = 160) String name,
            String description,
            String category,
            UUID lifeAreaId,
            UUID goalId,
            LocalDate startDate,
            LocalDate deadline,
            @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL") String priority,
            @Pattern(regexp = "ACTIVE|PAUSED|COMPLETED|ARCHIVED") String status
    ) {}

    public record PhaseRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 500) String description,
            Integer sortOrder,
            LocalDate deadline
    ) {}

    public record SubjectRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 500) String description,
            Integer sortOrder,
            LocalDate deadline
    ) {}

    public record TopicRequest(
            @NotBlank @Size(max = 200) String name,
            String description,
            Integer sortOrder,
            @Min(5) @Max(2400) Integer estimatedMinutes,
            Boolean practiceRequired,
            Boolean revisionRequired,
            LocalDate deadline,
            @Pattern(regexp = "NOT_STARTED|IN_PROGRESS|COMPLETED") String status
    ) {}

    public record SubtopicRequest(
            @NotBlank @Size(max = 200) String name,
            Integer sortOrder,
            @Min(5) @Max(1200) Integer estimatedMinutes,
            @Pattern(regexp = "NOT_STARTED|IN_PROGRESS|COMPLETED") String status
    ) {}

    public record LearningTaskRequest(
            @NotBlank @Size(max = 220) String title,
            @Pattern(regexp = "STUDY|PRACTICE|REVISION|PROJECT|READING") String taskType,
            UUID subtopicId,
            @Min(5) @Max(1200) Integer estimatedMinutes,
            @Pattern(regexp = "NOT_STARTED|IN_PROGRESS|COMPLETED") String status,
            Integer sortOrder
    ) {}

    public record TopicProgressRequest(
            @NotBlank @Pattern(regexp = "NOT_STARTED|IN_PROGRESS|COMPLETED") String status,
            @Min(0) @Max(100) Integer completionPercent,
            @Min(0) @Max(10000) Integer actualMinutes,
            String notes
    ) {}

    public record DependencyRequest(
            @NotNull UUID roadmapId,
            @NotBlank @Pattern(regexp = "PHASE|SUBJECT|TOPIC") String sourceType,
            @NotNull UUID sourceId,
            @NotBlank @Pattern(regexp = "PHASE|SUBJECT|TOPIC") String dependsOnType,
            @NotNull UUID dependsOnId
    ) {}

    public record LearningTaskNode(
            UUID id, UUID topicId, UUID subtopicId, String title, String taskType,
            int estimatedMinutes, String status, int sortOrder
    ) {}

    public record SubtopicNode(
            UUID id, UUID topicId, String name, int estimatedMinutes, String status, int sortOrder
    ) {}

    public record TopicNode(
            UUID id, UUID subjectId, String name, String description, int estimatedMinutes,
            int actualMinutes, boolean practiceRequired, boolean revisionRequired,
            LocalDate deadline, String status, int sortOrder,
            List<SubtopicNode> subtopics,
            List<LearningTaskNode> tasks
    ) {}

    public record SubjectNode(
            UUID id, UUID phaseId, String name, String description,
            int estimatedMinutes, LocalDate deadline, int sortOrder,
            List<TopicNode> topics
    ) {}

    public record PhaseNode(
            UUID id, UUID roadmapId, String name, String description,
            int estimatedMinutes, LocalDate deadline, int sortOrder,
            List<SubjectNode> subjects
    ) {}

    public record DependencyResponse(
            UUID id, UUID roadmapId, String sourceType, UUID sourceId, String dependsOnType, UUID dependsOnId
    ) {}

    public record RoadmapSummaryResponse(
            UUID id,
            UUID lifeAreaId,
            UUID goalId,
            UUID sourceDocumentId,
            String name,
            String description,
            String category,
            LocalDate startDate,
            LocalDate deadline,
            String priority,
            String status,
            int estimatedMinutes,
            int actualMinutes,
            int progressPercent,
            int topicCount,
            int completedTopicCount,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record RoadmapTreeResponse(
            RoadmapSummaryResponse roadmap,
            List<PhaseNode> phases,
            List<DependencyResponse> dependencies
    ) {}
}

