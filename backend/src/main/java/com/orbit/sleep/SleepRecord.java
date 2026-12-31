package com.orbit.sleep;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "sleep_records")
public class SleepRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "sleep_date", nullable = false) private LocalDate sleepDate;
    @Column(name = "bedtime", nullable = false) private Instant bedtime;
    @Column(name = "wake_time", nullable = false) private Instant wakeTime;
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes;
    @Column(name = "quality_rating") private Integer qualityRating;
    @Column(name = "notes", length = 500) private String notes;
    @Column(name = "source", nullable = false, length = 24) private String source = "MANUAL";
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getSleepDate() { return sleepDate; }
    public void setSleepDate(LocalDate sleepDate) { this.sleepDate = sleepDate; }
    public Instant getBedtime() { return bedtime; }
    public void setBedtime(Instant bedtime) { this.bedtime = bedtime; }
    public Instant getWakeTime() { return wakeTime; }
    public void setWakeTime(Instant wakeTime) { this.wakeTime = wakeTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getQualityRating() { return qualityRating; }
    public void setQualityRating(Integer qualityRating) { this.qualityRating = qualityRating; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

