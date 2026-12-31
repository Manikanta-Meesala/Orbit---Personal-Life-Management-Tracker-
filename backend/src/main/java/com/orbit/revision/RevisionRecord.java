package com.orbit.revision;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "revision_records")
public class RevisionRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "topic_id", nullable = false) private UUID topicId;
    @Column(name = "revision_number", nullable = false) private int revisionNumber = 1;
    @Column(name = "revised_date", nullable = false) private LocalDate revisedDate;
    @Column(name = "confidence_rating", nullable = false) private int confidenceRating = 3;
    @Column(name = "interval_days", nullable = false) private int intervalDays = 1;
    @Column(name = "next_review_date", nullable = false) private LocalDate nextReviewDate;
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes = 0;
    @Column(name = "notes", length = 500) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public int getRevisionNumber() { return revisionNumber; }
    public void setRevisionNumber(int revisionNumber) { this.revisionNumber = revisionNumber; }
    public LocalDate getRevisedDate() { return revisedDate; }
    public void setRevisedDate(LocalDate revisedDate) { this.revisedDate = revisedDate; }
    public int getConfidenceRating() { return confidenceRating; }
    public void setConfidenceRating(int confidenceRating) { this.confidenceRating = confidenceRating; }
    public int getIntervalDays() { return intervalDays; }
    public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }
    public LocalDate getNextReviewDate() { return nextReviewDate; }
    public void setNextReviewDate(LocalDate nextReviewDate) { this.nextReviewDate = nextReviewDate; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

