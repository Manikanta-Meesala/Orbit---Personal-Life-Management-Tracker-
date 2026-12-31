package com.orbit.fitness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "workout_sets")
public class WorkoutSet extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "session_id", nullable = false) private UUID sessionId;
    @Column(name = "exercise_id", nullable = false) private UUID exerciseId;
    @Column(name = "set_number", nullable = false) private int setNumber = 1;
    @Column(name = "reps", nullable = false) private int reps = 0;
    @Column(name = "weight_kg", nullable = false) private double weightKg = 0;
    @Column(name = "duration_seconds") private Integer durationSeconds;
    @Column(name = "rest_seconds") private Integer restSeconds;
    @Column(name = "is_pr", nullable = false) private boolean pr = false;
    @Column(name = "notes", length = 300) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getSessionId() { return sessionId; }
    public void setSessionId(UUID sessionId) { this.sessionId = sessionId; }
    public UUID getExerciseId() { return exerciseId; }
    public void setExerciseId(UUID exerciseId) { this.exerciseId = exerciseId; }
    public int getSetNumber() { return setNumber; }
    public void setSetNumber(int setNumber) { this.setNumber = setNumber; }
    public int getReps() { return reps; }
    public void setReps(int reps) { this.reps = reps; }
    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public Integer getRestSeconds() { return restSeconds; }
    public void setRestSeconds(Integer restSeconds) { this.restSeconds = restSeconds; }
    public boolean isPr() { return pr; }
    public void setPr(boolean pr) { this.pr = pr; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
