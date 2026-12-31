package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "subjects")
public class Subject extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "roadmap_id", nullable = false) private UUID roadmapId;
    @Column(name = "phase_id", nullable = false) private UUID phaseId;
    @Column(name = "name", nullable = false, length = 160) private String name;
    @Column(name = "description", length = 500) private String description;
    @Column(name = "sort_order", nullable = false) private int sortOrder = 0;
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes = 0;
    @Column(name = "deadline") private LocalDate deadline;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getRoadmapId() { return roadmapId; }
    public void setRoadmapId(UUID roadmapId) { this.roadmapId = roadmapId; }
    public UUID getPhaseId() { return phaseId; }
    public void setPhaseId(UUID phaseId) { this.phaseId = phaseId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
}

