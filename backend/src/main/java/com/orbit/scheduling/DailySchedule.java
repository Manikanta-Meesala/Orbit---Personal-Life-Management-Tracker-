package com.orbit.scheduling;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "daily_schedules")
public class DailySchedule extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "schedule_date", nullable = false) private LocalDate scheduleDate;
    @Column(name = "strategy", nullable = false, length = 24) private String strategy = "BALANCED";
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "generated_at") private Instant generatedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getScheduleDate() { return scheduleDate; }
    public void setScheduleDate(LocalDate scheduleDate) { this.scheduleDate = scheduleDate; }
    public String getStrategy() { return strategy; }
    public void setStrategy(String strategy) { this.strategy = strategy; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
}

