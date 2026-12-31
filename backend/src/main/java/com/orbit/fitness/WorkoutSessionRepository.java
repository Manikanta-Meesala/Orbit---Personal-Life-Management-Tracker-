package com.orbit.fitness;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, UUID> {
    List<WorkoutSession> findByUserIdAndDeletedAtIsNullOrderByWorkoutDateDescCreatedAtDesc(UUID userId);
    List<WorkoutSession> findByUserIdAndWorkoutDateAndDeletedAtIsNull(UUID userId, LocalDate date);
    Optional<WorkoutSession> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

