package com.orbit.revision;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PracticeRecordRepository extends JpaRepository<PracticeRecord, UUID> {
    List<PracticeRecord> findByUserIdOrderByPracticeDateDescCreatedAtDesc(UUID userId);
}

