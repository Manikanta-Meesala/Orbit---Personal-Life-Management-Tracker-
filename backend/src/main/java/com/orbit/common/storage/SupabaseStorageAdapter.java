package com.orbit.common.storage;

import com.orbit.common.config.OrbitProperties;
import com.orbit.common.exception.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Duration;

/**
 * Production Supabase Storage adapter. Full HTTP upload & signed URL integration
 * is wired in Milestone 3 (Documents & Roadmap Import) when document APIs are enabled.
 */
@Service
@ConditionalOnProperty(name = "orbit.storage.provider", havingValue = "supabase")
public class SupabaseStorageAdapter implements FileStorageService {

    private final OrbitProperties.Storage storageConfig;

    public SupabaseStorageAdapter(OrbitProperties properties) {
        this.storageConfig = properties.storage();
    }

    @Override
    public StoredObject store(String namespace, String originalFilename, String contentType, InputStream content, long sizeBytes) {
        ensureConfigured();
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "SUPABASE_PENDING_M3",
                "Supabase Storage upload adapter will be activated in Milestone 3.");
    }

    @Override
    public InputStream load(String storageKey) {
        ensureConfigured();
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "SUPABASE_PENDING_M3",
                "Supabase Storage download adapter will be activated in Milestone 3.");
    }

    @Override
    public void delete(String storageKey) {
        ensureConfigured();
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "SUPABASE_PENDING_M3",
                "Supabase Storage delete adapter will be activated in Milestone 3.");
    }

    @Override
    public String createSignedDownloadUrl(String storageKey, Duration ttl) {
        ensureConfigured();
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "SUPABASE_PENDING_M3",
                "Supabase Storage signed URL adapter will be activated in Milestone 3.");
    }

    private void ensureConfigured() {
        if (storageConfig.supabaseUrl() == null || storageConfig.supabaseUrl().isBlank()
                || storageConfig.supabaseServiceRoleKey() == null || storageConfig.supabaseServiceRoleKey().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_NOT_CONFIGURED",
                    "Supabase Storage credentials are not configured.");
        }
    }
}

