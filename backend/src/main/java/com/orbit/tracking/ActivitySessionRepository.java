package com.orbit.tracking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ActivitySessionRepository extends JpaRepository<ActivitySession, UUID> {
    Optional<ActivitySession> findFirstByUserIdAndStatusInAndDeletedAtIsNull(UUID userId, List<String> statuses);
    Optional<ActivitySession> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
    Page<ActivitySession> findByUserIdAndDeletedAtIsNullOrderByStartedAtDesc(UUID userId, Pageable pageable);
}

