package com.orbit.documents;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DocumentDtos {
    private DocumentDtos() {}

    public record ParsedTask(
            String title,
            String taskType,
            int estimatedMinutes
    ) {}

    public record ParsedSubtopic(
            String name,
            int estimatedMinutes,
            List<ParsedTask> tasks
    ) {}

    public record ParsedTopic(
            String name,
            int estimatedMinutes,
            boolean practiceRequired,
            boolean revisionRequired,
            LocalDate deadline,
            List<ParsedSubtopic> subtopics,
            List<ParsedTask> tasks
    ) {}

    public record ParsedSubject(
            String name,
            List<ParsedTopic> topics
    ) {}

    public record ParsedPhase(
            String name,
            List<ParsedSubject> subjects
    ) {}

    public record ParsedRoadmapPreview(
            String roadmapName,
            String description,
            String category,
            LocalDate deadline,
            List<ParsedPhase> phases
    ) {}

    public record ParseTextRequest(
            @NotBlank(message = "Roadmap title is required.")
            @Size(max = 160)
            String roadmapName,

            @NotBlank(message = "Paste roadmap text to parse.")
            String rawText,

            String category
    ) {}

    public record CommitDocumentRequest(
            UUID lifeAreaId,
            UUID goalId,
            String priority,
            LocalDate startDate,
            LocalDate deadline,
            ParsedRoadmapPreview editedPreview
    ) {}

    public record DocumentResponse(
            UUID id,
            String originalFilename,
            String mimeType,
            long sizeBytes,
            String sha256Hash,
            String extractionStatus,
            String extractionMethod,
            boolean duplicateDetected,
            UUID committedRoadmapId,
            ParsedRoadmapPreview preview,
            List<String> warnings,
            Instant createdAt
    ) {}
}

