package com.orbit.common.storage;

import java.io.InputStream;
import java.time.Duration;

/**
 * Portable object storage port. Database tables store only metadata and storage keys.
 * Implementations: LocalDiskStorageAdapter (dev) and SupabaseStorageAdapter (prod).
 */
public interface FileStorageService {
    StoredObject store(String namespace, String originalFilename, String contentType, InputStream content, long sizeBytes);

    InputStream load(String storageKey);

    void delete(String storageKey);

    String createSignedDownloadUrl(String storageKey, Duration ttl);

    record StoredObject(String storageKey, String sha256Hash, long sizeBytes) {}
}

