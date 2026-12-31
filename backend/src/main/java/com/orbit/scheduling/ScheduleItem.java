package com.orbit.scheduling;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "schedule_items")
public class ScheduleItem extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "daily_schedule_id", nullable = false) private UUID dailyScheduleId;
    @Column(name = "activity_id") private UUID activityId;
    @Column(name = "topic_id") private UUID topicId;
    @Column(name = "life_area_id") private UUID lifeAreaId;
    @Column(name = "title", nullable = false, length = 200) private String title;
    @Column(name = "category", nullable = false, length = 40) private String category = "TASK";
    @Column(name = "start_time", nullable = false) private LocalTime startTime;
    @Column(name = "end_time", nullable = false) private LocalTime endTime;
    @Column(name = "planned_minutes", nullable = false) private int plannedMinutes = 30;
    @Column(name = "actual_minutes", nullable = false) private int actualMinutes = 0;
    @Column(name = "priority", nullable = false, length = 16) private String priority = "MEDIUM";
    @Column(name = "status", nullable = false, length = 24) private String status = "PLANNED";
    @Column(name = "source_type", nullable = false, length = 24) private String sourceType = "MANUAL";
    @Column(name = "generated_by", nullable = false, length = 16) private String generatedBy = "USER";
    @Column(name = "is_locked", nullable = false) private boolean locked = false;
    @Column(name = "reason", length = 320) private String reason;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "sort_order", nullable = false) private int sortOrder = 0;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getDailyScheduleId() { return dailyScheduleId; }
    public void setDailyScheduleId(UUID dailyScheduleId) { this.dailyScheduleId = dailyScheduleId; }
    public UUID getActivityId() { return activityId; }
    public void setActivityId(UUID activityId) { this.activityId = activityId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public UUID getLifeAreaId() { return lifeAreaId; }
    public void setLifeAreaId(UUID lifeAreaId) { this.lifeAreaId = lifeAreaId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getPlannedMinutes() { return plannedMinutes; }
    public void setPlannedMinutes(int plannedMinutes) { this.plannedMinutes = plannedMinutes; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(String generatedBy) { this.generatedBy = generatedBy; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

