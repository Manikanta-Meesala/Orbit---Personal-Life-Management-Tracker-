package com.orbit.goals;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GoalRepository extends JpaRepository<Goal, UUID> {
    List<Goal> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
    List<Goal> findByUserIdAndStatusAndDeletedAtIsNullOrderByTargetDateAsc(UUID userId, String status);
    List<Goal> findByUserIdAndHorizonAndDeletedAtIsNullOrderByTargetDateAsc(UUID userId, String horizon);
    List<Goal> findByUserIdAndLifeAreaIdAndDeletedAtIsNull(UUID userId, UUID lifeAreaId);
    List<Goal> findTop5ByUserIdAndStatusAndTargetDateGreaterThanEqualAndDeletedAtIsNullOrderByTargetDateAsc(
            UUID userId, String status, LocalDate date
    );
    Optional<Goal> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
    long countByUserIdAndStatusAndDeletedAtIsNull(UUID userId, String status);
    long countByUserIdAndLifeAreaIdAndDeletedAtIsNull(UUID userId, UUID lifeAreaId);
    long countByUserIdAndLifeAreaIdAndStatusAndDeletedAtIsNull(UUID userId, UUID lifeAreaId, String status);
}

