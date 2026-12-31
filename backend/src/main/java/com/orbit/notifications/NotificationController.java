package com.orbit.notifications;

import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationRepository notifRepo;
    private final PushSubscriptionRepository subRepo;
    private final CurrentUserProvider currentUserProvider;

    public NotificationController(
            NotificationRepository notifRepo,
            PushSubscriptionRepository subRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.notifRepo = notifRepo;
        this.subRepo = subRepo;
        this.currentUserProvider = currentUserProvider;
    }

    public record PushSubRequest(@NotBlank String endpoint, @NotBlank String p256dhKey, @NotBlank String authKey, String userAgent) {}

    @GetMapping
    public List<Notification> list() {
        return notifRepo.findByUserIdOrderByCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/{id}/read")
    @Transactional
    public Notification markRead(@PathVariable UUID id) {
        Notification n = notifRepo.findByIdAndUserId(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        n.setRead(true);
        n.setReadAt(Instant.now());
        return notifRepo.save(n);
    }

    @PostMapping("/read-all")
    @Transactional
    public void markAllRead() {
        Instant now = Instant.now();
        for (Notification n : notifRepo.findByUserIdOrderByCreatedAtDesc(currentUserProvider.getUserId())) {
            if (!n.isRead()) {
                n.setRead(true);
                n.setReadAt(now);
                notifRepo.save(n);
            }
        }
    }

    @PostMapping("/push-subscriptions")
    @Transactional
    public ResponseEntity<PushSubscription> registerPush(@Valid @RequestBody PushSubRequest req) {
        UUID userId = currentUserProvider.getUserId();
        PushSubscription sub = subRepo.findByEndpoint(req.endpoint()).orElseGet(PushSubscription::new);
        sub.setUserId(userId);
        sub.setEndpoint(req.endpoint());
        sub.setP256dhKey(req.p256dhKey());
        sub.setAuthKey(req.authKey());
        sub.setUserAgent(req.userAgent());
        sub.setActive(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(subRepo.save(sub));
    }

    @DeleteMapping("/push-subscriptions/{id}")
    public ResponseEntity<Void> removePush(@PathVariable UUID id) {
        PushSubscription sub = subRepo.findByIdAndUserId(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Push subscription not found."));
        subRepo.delete(sub);
        return ResponseEntity.noContent().build();
    }
}

