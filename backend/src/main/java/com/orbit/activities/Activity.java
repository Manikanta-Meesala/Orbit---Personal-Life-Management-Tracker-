package com.orbit.activities;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "activities")
public class Activity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "life_area_id")
    private UUID lifeAreaId;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(name = "goal_id")
    private UUID goalId;

    @Column(name = "recurring_rule_id")
    private UUID recurringRuleId;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "estimated_minutes", nullable = false)
    private int estimatedMinutes = 30;

    @Column(name = "actual_minutes", nullable = false)
    private int actualMinutes = 0;

    @Column(name = "priority", nullable = false, length = 16)
    private String priority = "MEDIUM"; // LOW, MEDIUM, HIGH, CRITICAL

    @Column(name = "tracking_type", nullable = false, length = 24)
    private String trackingType = "SIMPLE";
    // SIMPLE, DURATION, COUNT, REPETITION, WEIGHT_MEASUREMENT, TOPIC_PROGRESS, CUSTOM

    @Column(name = "target_value")
    private Double targetValue;

    @Column(name = "achieved_value")
    private Double achievedValue;

    @Column(name = "target_unit", length = 40)
    private String targetUnit;

    @Column(name = "custom_config_json", columnDefinition = "TEXT")
    private String customConfigJson;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "PENDING"; // PENDING, IN_PROGRESS, PARTIAL, COMPLETED, SKIPPED

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getLifeAreaId() { return lifeAreaId; }
    public void setLifeAreaId(UUID lifeAreaId) { this.lifeAreaId = lifeAreaId; }
    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public UUID getGoalId() { return goalId; }
    public void setGoalId(UUID goalId) { this.goalId = goalId; }
    public UUID getRecurringRuleId() { return recurringRuleId; }
    public void setRecurringRuleId(UUID recurringRuleId) { this.recurringRuleId = recurringRuleId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getTrackingType() { return trackingType; }
    public void setTrackingType(String trackingType) { this.trackingType = trackingType; }
    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double targetValue) { this.targetValue = targetValue; }
    public Double getAchievedValue() { return achievedValue; }
    public void setAchievedValue(Double achievedValue) { this.achievedValue = achievedValue; }
    public String getTargetUnit() { return targetUnit; }
    public void setTargetUnit(String targetUnit) { this.targetUnit = targetUnit; }
    public String getCustomConfigJson() { return customConfigJson; }
    public void setCustomConfigJson(String customConfigJson) { this.customConfigJson = customConfigJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

