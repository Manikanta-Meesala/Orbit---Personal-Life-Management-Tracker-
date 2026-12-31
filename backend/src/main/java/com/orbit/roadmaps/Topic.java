package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "topics")
public class Topic extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "roadmap_id", nullable = false) private UUID roadmapId;
    @Column(name = "subject_id", nullable = false) private UUID subjectId;
    @Column(name = "name", nullable = false, length = 200) private String name;
    @Column(name = "description", columnDefinition = "TEXT") private String description;
    @Column(name = "sort_order", nullable = false) private int sortOrder = 0;
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes = 60;
    @Column(name = "actual_minutes", nullable = false) private int actualMinutes = 0;
    @Column(name = "practice_required", nullable = false) private boolean practiceRequired = false;
    @Column(name = "revision_required", nullable = false) private boolean revisionRequired = true;
    @Column(name = "deadline") private LocalDate deadline;
    @Column(name = "status", nullable = false, length = 24) private String status = "NOT_STARTED";

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getRoadmapId() { return roadmapId; }
    public void setRoadmapId(UUID roadmapId) { this.roadmapId = roadmapId; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID subjectId) { this.subjectId = subjectId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public boolean isPracticeRequired() { return practiceRequired; }
    public void setPracticeRequired(boolean practiceRequired) { this.practiceRequired = practiceRequired; }
    public boolean isRevisionRequired() { return revisionRequired; }
    public void setRevisionRequired(boolean revisionRequired) { this.revisionRequired = revisionRequired; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

