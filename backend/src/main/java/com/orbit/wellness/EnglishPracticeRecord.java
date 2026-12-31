package com.orbit.wellness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "english_practice_records")
public class EnglishPracticeRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "practice_date", nullable = false) private LocalDate practiceDate;
    @Column(name = "skill_type", nullable = false, length = 24) private String skillType = "SPEAKING";
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes;
    @Column(name = "confidence_rating") private Integer confidenceRating;
    @Column(name = "notes", length = 400) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getPracticeDate() { return practiceDate; }
    public void setPracticeDate(LocalDate practiceDate) { this.practiceDate = practiceDate; }
    public String getSkillType() { return skillType; }
    public void setSkillType(String skillType) { this.skillType = skillType; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getConfidenceRating() { return confidenceRating; }
    public void setConfidenceRating(Integer confidenceRating) { this.confidenceRating = confidenceRating; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

