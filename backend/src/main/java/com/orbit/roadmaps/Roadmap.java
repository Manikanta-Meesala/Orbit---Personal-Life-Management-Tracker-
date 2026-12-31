package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "roadmaps")
public class Roadmap extends BaseEntity {

    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "life_area_id") private UUID lifeAreaId;
    @Column(name = "goal_id") private UUID goalId;
    @Column(name = "source_document_id") private UUID sourceDocumentId;
    @Column(name = "name", nullable = false, length = 160) private String name;
    @Column(name = "description", columnDefinition = "TEXT") private String description;
    @Column(name = "category", length = 80) private String category;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "deadline") private LocalDate deadline;
    @Column(name = "priority", nullable = false, length = 16) private String priority = "MEDIUM";
    @Column(name = "status", nullable = false, length = 24) private String status = "ACTIVE";
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes = 0;
    @Column(name = "actual_minutes", nullable = false) private int actualMinutes = 0;
    @Column(name = "progress_percent", nullable = false) private int progressPercent = 0;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getLifeAreaId() { return lifeAreaId; }
    public void setLifeAreaId(UUID lifeAreaId) { this.lifeAreaId = lifeAreaId; }
    public UUID getGoalId() { return goalId; }
    public void setGoalId(UUID goalId) { this.goalId = goalId; }
    public UUID getSourceDocumentId() { return sourceDocumentId; }
    public void setSourceDocumentId(UUID sourceDocumentId) { this.sourceDocumentId = sourceDocumentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

