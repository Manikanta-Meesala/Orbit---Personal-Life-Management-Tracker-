package com.orbit.wellness;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface MeditationRecordRepository extends JpaRepository<MeditationRecord, UUID> {
    List<MeditationRecord> findByUserIdOrderBySessionDateDescCreatedAtDesc(UUID userId);
    Optional<MeditationRecord> findByIdAndUserId(UUID id, UUID userId);
}

interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    List<JournalEntry> findByUserIdAndDeletedAtIsNullOrderByEntryDateDescCreatedAtDesc(UUID userId);
    Optional<JournalEntry> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

interface SpiritualRecordRepository extends JpaRepository<SpiritualRecord, UUID> {
    List<SpiritualRecord> findByUserIdOrderBySessionDateDescCreatedAtDesc(UUID userId);
    Optional<SpiritualRecord> findByIdAndUserId(UUID id, UUID userId);
}

interface VocabularyEntryRepository extends JpaRepository<VocabularyEntry, UUID> {
    List<VocabularyEntry> findByUserIdOrderByLearnedDateDescCreatedAtDesc(UUID userId);
    Optional<VocabularyEntry> findByIdAndUserId(UUID id, UUID userId);
}

interface EnglishPracticeRepository extends JpaRepository<EnglishPracticeRecord, UUID> {
    List<EnglishPracticeRecord> findByUserIdOrderByPracticeDateDescCreatedAtDesc(UUID userId);
    Optional<EnglishPracticeRecord> findByIdAndUserId(UUID id, UUID userId);
}

interface BookRepository extends JpaRepository<Book, UUID> {
    List<Book> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
    Optional<Book> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

interface ReadingRecordRepository extends JpaRepository<ReadingRecord, UUID> {
    List<ReadingRecord> findByBookIdAndUserIdOrderBySessionDateDesc(UUID bookId, UUID userId);
}

