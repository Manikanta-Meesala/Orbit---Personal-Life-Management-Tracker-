package com.orbit.roadmaps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TopicProgressRepository extends JpaRepository<TopicProgress, UUID> {
    Optional<TopicProgress> findByTopicIdAndUserId(UUID topicId, UUID userId);
}

