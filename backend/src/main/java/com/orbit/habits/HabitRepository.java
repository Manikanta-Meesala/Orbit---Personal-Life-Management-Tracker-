package com.orbit.habits;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HabitRepository extends JpaRepository<Habit, UUID> {
    List<Habit> findByUserIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID userId);
    List<Habit> findByUserIdAndArchivedFalseAndDeletedAtIsNullOrderByCreatedAtAsc(UUID userId);
    Optional<Habit> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
    long countByUserIdAndLifeAreaIdAndArchivedFalseAndDeletedAtIsNull(UUID userId, UUID lifeAreaId);
}

