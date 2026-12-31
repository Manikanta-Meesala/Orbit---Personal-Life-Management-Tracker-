package com.orbit.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DashboardLayoutRepository extends JpaRepository<DashboardLayout, UUID> {
    Optional<DashboardLayout> findByUserId(UUID userId);
}

