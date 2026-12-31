package com.orbit.documents;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "imported_documents")
public class ImportedDocument extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "original_filename", nullable = false, length = 255) private String originalFilename;
    @Column(name = "mime_type", nullable = false, length = 120) private String mimeType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes = 0L;
    @Column(name = "sha256_hash", nullable = false, length = 64) private String sha256Hash;
    @Column(name = "storage_key", nullable = false, length = 512) private String storageKey;
    @Column(name = "extraction_status", nullable = false, length = 24) private String extractionStatus = "PREVIEW_READY";
    @Column(name = "extraction_method", nullable = false, length = 24) private String extractionMethod = "HEURISTIC";
    @Column(name = "preview_json", columnDefinition = "TEXT") private String previewJson;
    @Column(name = "warnings_json", columnDefinition = "TEXT") private String warningsJson;
    @Column(name = "duplicate_detected", nullable = false) private boolean duplicateDetected = false;
    @Column(name = "committed_roadmap_id") private UUID committedRoadmapId;
    @Column(name = "deleted_at") private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getExtractionStatus() { return extractionStatus; }
    public void setExtractionStatus(String extractionStatus) { this.extractionStatus = extractionStatus; }
    public String getExtractionMethod() { return extractionMethod; }
    public void setExtractionMethod(String extractionMethod) { this.extractionMethod = extractionMethod; }
    public String getPreviewJson() { return previewJson; }
    public void setPreviewJson(String previewJson) { this.previewJson = previewJson; }
    public String getWarningsJson() { return warningsJson; }
    public void setWarningsJson(String warningsJson) { this.warningsJson = warningsJson; }
    public boolean isDuplicateDetected() { return duplicateDetected; }
    public void setDuplicateDetected(boolean duplicateDetected) { this.duplicateDetected = duplicateDetected; }
    public UUID getCommittedRoadmapId() { return committedRoadmapId; }
    public void setCommittedRoadmapId(UUID committedRoadmapId) { this.committedRoadmapId = committedRoadmapId; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

