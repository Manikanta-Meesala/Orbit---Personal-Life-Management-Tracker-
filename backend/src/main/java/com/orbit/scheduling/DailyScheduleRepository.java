package com.orbit.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyScheduleRepository extends JpaRepository<DailySchedule, UUID> {
    Optional<DailySchedule> findByUserIdAndScheduleDate(UUID userId, LocalDate date);
    List<DailySchedule> findByUserIdAndScheduleDateBetweenOrderByScheduleDateAsc(
            UUID userId, LocalDate start, LocalDate end
    );
}

