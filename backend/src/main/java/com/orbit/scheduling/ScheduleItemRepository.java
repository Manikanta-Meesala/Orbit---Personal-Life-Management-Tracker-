package com.orbit.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduleItemRepository extends JpaRepository<ScheduleItem, UUID> {
    List<ScheduleItem> findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(
            UUID dailyScheduleId, UUID userId
    );
    Optional<ScheduleItem> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

