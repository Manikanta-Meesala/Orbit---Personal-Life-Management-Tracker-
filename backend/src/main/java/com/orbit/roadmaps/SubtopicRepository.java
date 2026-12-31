package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubtopicRepository extends JpaRepository<Subtopic, UUID> {
    List<Subtopic> findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(UUID roadmapId, UUID userId);
    Optional<Subtopic> findByIdAndUserId(UUID id, UUID userId);
}

