package com.orbit.fitness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exercises")
public class Exercise extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "name", nullable = false, length = 120) private String name;
    @Column(name = "muscle_group", nullable = false, length = 60) private String muscleGroup;
    @Column(name = "description", length = 400) private String description;
    @Column(name = "is_custom", nullable = false) private boolean custom = true;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(String muscleGroup) { this.muscleGroup = muscleGroup; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

