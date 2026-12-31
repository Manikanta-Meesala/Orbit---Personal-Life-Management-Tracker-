package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningTaskRepository extends JpaRepository<LearningTask, UUID> {
    List<LearningTask> findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(UUID roadmapId, UUID userId);
    Optional<LearningTask> findByIdAndUserId(UUID id, UUID userId);
}

