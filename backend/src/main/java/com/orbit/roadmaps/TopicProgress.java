package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "topic_progress")
public class TopicProgress extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "topic_id", nullable = false, unique = true) private UUID topicId;
    @Column(name = "status", nullable = false, length = 24) private String status = "NOT_STARTED";
    @Column(name = "completion_percent", nullable = false) private int completionPercent = 0;
    @Column(name = "actual_minutes", nullable = false) private int actualMinutes = 0;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "completed_at") private Instant completedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getCompletionPercent() { return completionPercent; }
    public void setCompletionPercent(int completionPercent) { this.completionPercent = completionPercent; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}

