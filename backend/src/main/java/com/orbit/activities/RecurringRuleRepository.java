package com.orbit.activities;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecurringRuleRepository extends JpaRepository<RecurringRule, UUID> {
    List<RecurringRule> findByUserIdAndActiveTrueOrderByStartDateAsc(UUID userId);
    Optional<RecurringRule> findByIdAndUserId(UUID id, UUID userId);
}

