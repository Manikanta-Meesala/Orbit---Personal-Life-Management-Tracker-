package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoadmapDependencyRepository extends JpaRepository<RoadmapDependency, UUID> {
    List<RoadmapDependency> findByRoadmapIdAndUserId(UUID roadmapId, UUID userId);
    Optional<RoadmapDependency> findByIdAndUserId(UUID id, UUID userId);
}

