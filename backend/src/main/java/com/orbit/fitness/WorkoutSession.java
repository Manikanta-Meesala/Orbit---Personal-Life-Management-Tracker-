package com.orbit.fitness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "workout_sessions")
public class WorkoutSession extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "plan_id") private UUID planId;
    @Column(name = "workout_date", nullable = false) private LocalDate workoutDate;
    @Column(name = "title", nullable = false, length = 120) private String title;
    @Column(name = "muscle_group", length = 60) private String muscleGroup;
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes = 60;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getPlanId() { return planId; }
    public void setPlanId(UUID planId) { this.planId = planId; }
    public LocalDate getWorkoutDate() { return workoutDate; }
    public void setWorkoutDate(LocalDate workoutDate) { this.workoutDate = workoutDate; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(String muscleGroup) { this.muscleGroup = muscleGroup; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

