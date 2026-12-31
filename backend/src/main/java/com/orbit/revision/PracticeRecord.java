package com.orbit.revision;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "practice_records")
public class PracticeRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "topic_id") private UUID topicId;
    @Column(name = "roadmap_id") private UUID roadmapId;
    @Column(name = "practice_type", nullable = false, length = 24) private String practiceType = "PYQ";
    @Column(name = "practice_date", nullable = false) private LocalDate practiceDate;
    @Column(name = "total_questions", nullable = false) private int totalQuestions;
    @Column(name = "correct_answers", nullable = false) private int correctAnswers;
    @Column(name = "incorrect_answers", nullable = false) private int incorrectAnswers;
    @Column(name = "accuracy_percent", nullable = false) private double accuracyPercent;
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes;
    @Column(name = "notes", length = 500) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public UUID getRoadmapId() { return roadmapId; }
    public void setRoadmapId(UUID roadmapId) { this.roadmapId = roadmapId; }
    public String getPracticeType() { return practiceType; }
    public void setPracticeType(String practiceType) { this.practiceType = practiceType; }
    public LocalDate getPracticeDate() { return practiceDate; }
    public void setPracticeDate(LocalDate practiceDate) { this.practiceDate = practiceDate; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getCorrectAnswers() { return correctAnswers; }
    public void setCorrectAnswers(int correctAnswers) { this.correctAnswers = correctAnswers; }
    public int getIncorrectAnswers() { return incorrectAnswers; }
    public void setIncorrectAnswers(int incorrectAnswers) { this.incorrectAnswers = incorrectAnswers; }
    public double getAccuracyPercent() { return accuracyPercent; }
    public void setAccuracyPercent(double accuracyPercent) { this.accuracyPercent = accuracyPercent; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

