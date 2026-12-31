package com.orbit.habits;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HabitLogRepository extends JpaRepository<HabitLog, UUID> {
    Optional<HabitLog> findByHabitIdAndUserIdAndLogDate(UUID habitId, UUID userId, LocalDate logDate);
    List<HabitLog> findByHabitIdAndUserIdOrderByLogDateDesc(UUID habitId, UUID userId);
    List<HabitLog> findByUserIdAndLogDateBetween(UUID userId, LocalDate start, LocalDate end);
    List<HabitLog> findByHabitIdAndUserIdAndLogDateBetweenOrderByLogDateAsc(
            UUID habitId, UUID userId, LocalDate start, LocalDate end
    );
}

