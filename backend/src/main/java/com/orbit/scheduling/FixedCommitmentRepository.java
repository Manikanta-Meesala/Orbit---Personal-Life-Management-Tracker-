package com.orbit.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FixedCommitmentRepository extends JpaRepository<FixedCommitment, UUID> {
    List<FixedCommitment> findByUserIdOrderByStartTimeAsc(UUID userId);
    List<FixedCommitment> findByUserIdAndActiveTrueOrderByStartTimeAsc(UUID userId);
    Optional<FixedCommitment> findByIdAndUserId(UUID id, UUID userId);
}

