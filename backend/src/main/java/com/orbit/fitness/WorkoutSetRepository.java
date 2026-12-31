package com.orbit.fitness;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkoutSetRepository extends JpaRepository<WorkoutSet, UUID> {
    List<WorkoutSet> findBySessionIdAndUserIdOrderBySetNumberAscCreatedAtAsc(UUID sessionId, UUID userId);
    List<WorkoutSet> findByUserIdAndExerciseIdOrderByCreatedAtDesc(UUID userId, UUID exerciseId);
    List<WorkoutSet> findByUserIdAndPrTrueOrderByCreatedAtDesc(UUID userId);
    Optional<WorkoutSet> findByIdAndUserId(UUID id, UUID userId);
}

