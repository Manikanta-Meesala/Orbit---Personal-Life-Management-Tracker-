package com.orbit.sleep;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SleepRecordRepository extends JpaRepository<SleepRecord, UUID> {
    List<SleepRecord> findByUserIdAndDeletedAtIsNullOrderBySleepDateDesc(UUID userId);
    List<SleepRecord> findByUserIdAndSleepDateGreaterThanEqualAndDeletedAtIsNullOrderBySleepDateDesc(UUID userId, LocalDate from);
    Optional<SleepRecord> findFirstByUserIdAndSleepDateAndDeletedAtIsNull(UUID userId, LocalDate date);
    Optional<SleepRecord> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

