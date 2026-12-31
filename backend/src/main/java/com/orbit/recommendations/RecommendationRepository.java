package com.orbit.recommendations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {
    List<Recommendation> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Recommendation> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status);
    Optional<Recommendation> findByIdAndUserId(UUID id, UUID userId);
}

