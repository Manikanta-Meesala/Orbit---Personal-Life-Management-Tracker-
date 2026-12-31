package com.orbit.wellness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "spiritual_records")
public class SpiritualRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "session_date", nullable = false) private LocalDate sessionDate;
    @Column(name = "activity_type", nullable = false, length = 60) private String activityType = "REFLECTION";
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes = 15;
    @Column(name = "notes", length = 500) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }
    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

