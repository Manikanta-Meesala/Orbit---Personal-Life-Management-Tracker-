package com.orbit.tracking;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "activity_sessions")
public class ActivitySession extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "activity_id") private UUID activityId;
    @Column(name = "schedule_item_id") private UUID scheduleItemId;
    @Column(name = "topic_id") private UUID topicId;
    @Column(name = "title", nullable = false, length = 200) private String title;
    @Column(name = "status", nullable = false, length = 16) private String status = "RUNNING"; // RUNNING, PAUSED, STOPPED
    @Column(name = "started_at", nullable = false) private Instant startedAt;
    @Column(name = "ended_at") private Instant endedAt;
    @Column(name = "planned_minutes", nullable = false) private int plannedMinutes = 0;
    @Column(name = "active_seconds", nullable = false) private long activeSeconds = 0L;
    @Column(name = "paused_seconds", nullable = false) private long pausedSeconds = 0L;
    @Column(name = "interruption_count", nullable = false) private int interruptionCount = 0;
    @Column(name = "manual_entry", nullable = false) private boolean manualEntry = false;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getActivityId() { return activityId; }
    public void setActivityId(UUID activityId) { this.activityId = activityId; }
    public UUID getScheduleItemId() { return scheduleItemId; }
    public void setScheduleItemId(UUID scheduleItemId) { this.scheduleItemId = scheduleItemId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }
    public int getPlannedMinutes() { return plannedMinutes; }
    public void setPlannedMinutes(int plannedMinutes) { this.plannedMinutes = plannedMinutes; }
    public long getActiveSeconds() { return activeSeconds; }
    public void setActiveSeconds(long activeSeconds) { this.activeSeconds = activeSeconds; }
    public long getPausedSeconds() { return pausedSeconds; }
    public void setPausedSeconds(long pausedSeconds) { this.pausedSeconds = pausedSeconds; }
    public int getInterruptionCount() { return interruptionCount; }
    public void setInterruptionCount(int interruptionCount) { this.interruptionCount = interruptionCount; }
    public boolean isManualEntry() { return manualEntry; }
    public void setManualEntry(boolean manualEntry) { this.manualEntry = manualEntry; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

