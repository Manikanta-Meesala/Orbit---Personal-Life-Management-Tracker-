package com.orbit.documents;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ImportedDocumentRepository extends JpaRepository<ImportedDocument, UUID> {
    List<ImportedDocument> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
    Optional<ImportedDocument> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);
    boolean existsByUserIdAndSha256HashAndDeletedAtIsNull(UUID userId, String sha256Hash);
}

