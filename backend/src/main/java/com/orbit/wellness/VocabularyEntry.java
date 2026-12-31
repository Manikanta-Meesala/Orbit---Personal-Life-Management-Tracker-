package com.orbit.wellness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "vocabulary_entries")
public class VocabularyEntry extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "word", nullable = false, length = 80) private String word;
    @Column(name = "meaning", nullable = false, length = 400) private String meaning;
    @Column(name = "example", length = 400) private String example;
    @Column(name = "mastered", nullable = false) private boolean mastered = false;
    @Column(name = "learned_date", nullable = false) private LocalDate learnedDate;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getWord() { return word; }
    public void setWord(String word) { this.word = word; }
    public String getMeaning() { return meaning; }
    public void setMeaning(String meaning) { this.meaning = meaning; }
    public String getExample() { return example; }
    public void setExample(String example) { this.example = example; }
    public boolean isMastered() { return mastered; }
    public void setMastered(boolean mastered) { this.mastered = mastered; }
    public LocalDate getLearnedDate() { return learnedDate; }
    public void setLearnedDate(LocalDate learnedDate) { this.learnedDate = learnedDate; }
}

