package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TopicRepository extends JpaRepository<Topic, UUID> {
    List<Topic> findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(UUID roadmapId, UUID userId);
    Optional<Topic> findByIdAndUserId(UUID id, UUID userId);
}

