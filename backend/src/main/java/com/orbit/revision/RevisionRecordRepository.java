package com.orbit.revision;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface RevisionRecordRepository extends JpaRepository<RevisionRecord, UUID> {
    List<RevisionRecord> findByUserIdOrderByRevisedDateDescCreatedAtDesc(UUID userId);
    List<RevisionRecord> findByTopicIdAndUserIdOrderByRevisionNumberDesc(UUID topicId, UUID userId);
    List<RevisionRecord> findByUserIdAndNextReviewDateLessThanEqualOrderByNextReviewDateAsc(UUID userId, LocalDate date);
    long countByTopicIdAndUserId(UUID topicId, UUID userId);
}

