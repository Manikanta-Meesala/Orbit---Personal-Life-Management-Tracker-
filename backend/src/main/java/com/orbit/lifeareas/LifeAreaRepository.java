package com.orbit.lifeareas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LifeAreaRepository extends JpaRepository<LifeArea, UUID> {
    List<LifeArea> findByUserIdAndDeletedAtIsNullOrderBySortOrderAscNameAsc(UUID userId);
    Optional<LifeArea> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
    boolean existsByUserIdAndDeletedAtIsNull(UUID userId);
    long countByUserIdAndDeletedAtIsNull(UUID userId);
}

