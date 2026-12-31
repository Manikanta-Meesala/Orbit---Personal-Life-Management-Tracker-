package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoadmapPhaseRepository extends JpaRepository<RoadmapPhase, UUID> {
    List<RoadmapPhase> findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(UUID roadmapId, UUID userId);
    Optional<RoadmapPhase> findByIdAndUserId(UUID id, UUID userId);
}

