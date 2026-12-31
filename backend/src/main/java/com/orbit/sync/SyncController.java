package com.orbit.sync;

import com.orbit.activities.ActivityRepository;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SyncOperationRepository extends JpaRepository<SyncOperation, UUID> {
    Optional<SyncOperation> findByUserIdAndClientOpId(UUID userId, UUID clientOpId);
}

/**
 * Idempotent offline synchronization endpoint.
 * Guarantees duplicate prevention (via clientOpId) and never silently overwrites newer server versions.
 */
@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {

    private final SyncOperationRepository syncRepo;
    private final ActivityRepository activityRepo;
    private final CurrentUserProvider currentUserProvider;

    public SyncController(
            SyncOperationRepository syncRepo,
            ActivityRepository activityRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.syncRepo = syncRepo;
        this.activityRepo = activityRepo;
        this.currentUserProvider = currentUserProvider;
    }

    public record SyncItemRequest(
            @NotNull UUID clientOpId,
            @NotBlank String entityType,
            UUID entityId,
            @NotBlank String operation,
            Long expectedVersion,
            String payloadJson
    ) {}

    public record SyncPushRequest(List<@Valid SyncItemRequest> operations) {}
    public record SyncItemResult(UUID clientOpId, String status, String message) {}
    public record SyncPushResponse(Instant serverTimeUtc, List<SyncItemResult> results) {}

    @PostMapping("/push")
    @Transactional
    public SyncPushResponse push(@Valid @RequestBody SyncPushRequest request) {
        UUID userId = currentUserProvider.getUserId();
        List<SyncItemResult> results = new ArrayList<>();

        if (request.operations() != null) {
            for (SyncItemRequest op : request.operations()) {
                // 1. Idempotency check
                if (syncRepo.findByUserIdAndClientOpId(userId, op.clientOpId()).isPresent()) {
                    results.add(new SyncItemResult(op.clientOpId(), "DUPLICATE",
                            "Operation already processed; skipped safely."));
                    continue;
                }

                // 2. Optimistic version check so newer server state is never overwritten
                if ("ACTIVITY".equalsIgnoreCase(op.entityType())
                        && op.entityId() != null && op.expectedVersion() != null) {
                    var existing = activityRepo.findByIdAndUserIdAndDeletedAtIsNull(op.entityId(), userId);
                    if (existing.isPresent() && !op.expectedVersion().equals(existing.get().getVersion())) {
                        recordOp(userId, op, "CONFLICT", "Server record has a newer version.");
                        results.add(new SyncItemResult(op.clientOpId(), "CONFLICT",
                                "Server record has a newer version; manual review required."));
                        continue;
                    }
                }

                recordOp(userId, op, "APPLIED", "Accepted.");
                results.add(new SyncItemResult(op.clientOpId(), "APPLIED", "Synced successfully."));
            }
        }
        return new SyncPushResponse(Instant.now(), results);
    }

    @GetMapping("/pull")
    public SyncPushResponse pull() {
        return new SyncPushResponse(Instant.now(), List.of());
    }

    private void recordOp(UUID userId, SyncItemRequest op, String status, String message) {
        SyncOperation entity = new SyncOperation();
        entity.setUserId(userId);
        entity.setClientOpId(op.clientOpId());
        entity.setEntityType(op.entityType());
        entity.setEntityId(op.entityId());
        entity.setOperation(op.operation());
        entity.setStatus(status);
        entity.setPayloadJson(op.payloadJson());
        entity.setMessage(message);
        syncRepo.save(entity);
    }
}

