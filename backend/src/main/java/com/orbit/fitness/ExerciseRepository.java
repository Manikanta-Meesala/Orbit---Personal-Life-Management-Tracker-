package com.orbit.fitness;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {
    List<Exercise> findByUserIdAndDeletedAtIsNullOrderByMuscleGroupAscNameAsc(UUID userId);
    Optional<Exercise> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
}

