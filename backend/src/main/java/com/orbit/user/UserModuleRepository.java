package com.orbit.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserModuleRepository extends JpaRepository<UserModule, UUID> {
    List<UserModule> findByUserIdOrderByModuleKeyAsc(UUID userId);
    Optional<UserModule> findByUserIdAndModuleKey(UUID userId, String moduleKey);
}

