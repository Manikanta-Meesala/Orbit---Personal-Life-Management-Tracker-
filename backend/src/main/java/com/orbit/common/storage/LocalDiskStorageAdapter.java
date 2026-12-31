package com.orbit.common.storage;

import com.orbit.common.config.OrbitProperties;
import com.orbit.common.exception.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "orbit.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalDiskStorageAdapter implements FileStorageService {

    private final Path rootDir;

    public LocalDiskStorageAdapter(OrbitProperties properties) {
        this.rootDir = Path.of(properties.storage().localDir()).toAbsolutePath().normalize();
    }

    @Override
    public StoredObject store(String namespace, String originalFilename, String contentType, InputStream content, long sizeBytes) {
        try {
            String safeNamespace = sanitizeSegment(namespace);
            String extension = extractSafeExtension(originalFilename);
            String key = safeNamespace + "/" + UUID.randomUUID() + extension;
            Path target = resolveSafe(key);
            Files.createDirectories(target.getParent());

            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            long written;
            try (DigestInputStream digestStream = new DigestInputStream(content, sha256);
                 var out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                written = digestStream.transferTo(out);
            }
            String hash = HexFormat.of().formatHex(sha256.digest());
            return new StoredObject(key, hash, written);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_WRITE_ERROR", "Failed to store file locally.");
        }
    }

    @Override
    public InputStream load(String storageKey) {
        try {
            Path target = resolveSafe(storageKey);
            if (!Files.exists(target)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "Stored file not found.");
            }
            return Files.newInputStream(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_READ_ERROR", "Failed to read stored file.");
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Path target = resolveSafe(storageKey);
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_DELETE_ERROR", "Failed to delete stored file.");
        }
    }

    @Override
    public String createSignedDownloadUrl(String storageKey, Duration ttl) {
        return "/api/v1/documents/local-file?key=" + storageKey;
    }

    private Path resolveSafe(String key) {
        Path resolved = rootDir.resolve(key).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STORAGE_KEY", "Invalid storage path.");
        }
        return resolved;
    }

    private String sanitizeSegment(String value) {
        return value.replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    private String extractSafeExtension(String filename) {
        if (filename == null) return "";
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        String ext = filename.substring(idx).toLowerCase().replaceAll("[^a-z0-9.]", "");
        return ext.length() <= 10 ? ext : "";
    }
}

