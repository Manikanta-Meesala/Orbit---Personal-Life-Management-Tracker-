package com.orbit.fitness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workout_plans")
public class WorkoutPlan extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "name", nullable = false, length = 120) private String name;
    @Column(name = "split_type", nullable = false, length = 24) private String splitType = "PPL";
    @Column(name = "description", length = 400) private String description;
    @Column(name = "active", nullable = false) private boolean active = true;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSplitType() { return splitType; }
    public void setSplitType(String splitType) { this.splitType = splitType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

