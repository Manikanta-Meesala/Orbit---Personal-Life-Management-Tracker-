package com.orbit.notifications;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "type", nullable = false, length = 40) private String type;
    @Column(name = "title", nullable = false, length = 160) private String title;
    @Column(name = "message", nullable = false, length = 500) private String message;
    @Column(name = "is_read", nullable = false) private boolean read = false;
    @Column(name = "scheduled_for") private Instant scheduledFor;
    @Column(name = "read_at") private Instant readAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public Instant getScheduledFor() { return scheduledFor; }
    public void setScheduledFor(Instant scheduledFor) { this.scheduledFor = scheduledFor; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
}

