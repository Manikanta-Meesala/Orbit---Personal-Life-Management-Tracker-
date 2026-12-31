package com.orbit.wellness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "journal_entries")
public class JournalEntry extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "entry_date", nullable = false) private LocalDate entryDate;
    @Column(name = "title", length = 160) private String title;
    @Column(name = "content", nullable = false, columnDefinition = "TEXT") private String content;
    @Column(name = "mood", length = 32) private String mood;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

