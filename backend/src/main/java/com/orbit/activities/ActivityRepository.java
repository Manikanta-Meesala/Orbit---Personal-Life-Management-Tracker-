package com.orbit.activities;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<Activity, UUID> {
    Optional<Activity> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

    List<Activity> findByUserIdAndScheduledDateAndDeletedAtIsNullOrderByStartTimeAscCreatedAtAsc(
            UUID userId, LocalDate scheduledDate
    );

    List<Activity> findByUserIdAndLifeAreaIdAndDeletedAtIsNull(UUID userId, UUID lifeAreaId);

    long countByUserIdAndLifeAreaIdAndDeletedAtIsNull(UUID userId, UUID lifeAreaId);

    long countByUserIdAndLifeAreaIdAndStatusAndDeletedAtIsNull(UUID userId, UUID lifeAreaId, String status);

    @Query("""
            SELECT a FROM Activity a
            WHERE a.userId = :userId
              AND a.deletedAt IS NULL
              AND (:scheduledDate IS NULL OR a.scheduledDate = :scheduledDate)
              AND (:status IS NULL OR a.status = :status)
              AND (:lifeAreaId IS NULL OR a.lifeAreaId = :lifeAreaId)
              AND (:goalId IS NULL OR a.goalId = :goalId)
            ORDER BY a.scheduledDate DESC NULLS LAST, a.startTime ASC NULLS LAST, a.createdAt DESC
            """)
    Page<Activity> search(
            @Param("userId") UUID userId,
            @Param("scheduledDate") LocalDate scheduledDate,
            @Param("status") String status,
            @Param("lifeAreaId") UUID lifeAreaId,
            @Param("goalId") UUID goalId,
            Pageable pageable
    );
}

