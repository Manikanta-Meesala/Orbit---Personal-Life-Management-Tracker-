package com.orbit.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SchedulePreferencesRepository extends JpaRepository<SchedulePreferences, UUID> {
    Optional<SchedulePreferences> findByUserId(UUID userId);
}

