package com.orbit.tracking;

import com.orbit.common.dto.PageResponse;
import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ConflictException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sessions")
public class SessionController {

    private final ActivitySessionRepository sessionRepository;
    private final SessionEventRepository eventRepository;
    private final CurrentUserProvider currentUserProvider;

    public SessionController(
            ActivitySessionRepository sessionRepository,
            SessionEventRepository eventRepository,
            CurrentUserProvider currentUserProvider
    ) {
        this.sessionRepository = sessionRepository;
        this.eventRepository = eventRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public record StartSessionRequest(
            @NotBlank String title,
            UUID activityId,
            UUID scheduleItemId,
            UUID topicId,
            Integer plannedMinutes,
            String notes
    ) {}

    public record ManualSessionRequest(
            @NotBlank String title,
            @NotNull Instant startedAt,
            @Min(1) int durationMinutes,
            Integer plannedMinutes,
            UUID activityId,
            UUID topicId,
            String notes
    ) {}

    public record SessionResponse(
            UUID id,
            UUID activityId,
            UUID scheduleItemId,
            UUID topicId,
            String title,
            String status,
            Instant startedAt,
            Instant endedAt,
            int plannedMinutes,
            long activeSeconds,
            long pausedSeconds,
            int interruptionCount,
            boolean manualEntry,
            String notes,
            Instant serverNowUtc
    ) {}

    @GetMapping("/active")
    @Transactional(readOnly = true)
    public ResponseEntity<SessionResponse> getActive() {
        UUID userId = currentUserProvider.getUserId();
        return sessionRepository.findFirstByUserIdAndStatusInAndDeletedAtIsNull(userId, List.of("RUNNING", "PAUSED"))
                .map(s -> ResponseEntity.ok(toResponse(userId, s)))
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping("/start")
    @Transactional
    public ResponseEntity<SessionResponse> start(@Valid @RequestBody StartSessionRequest req) {
        UUID userId = currentUserProvider.getUserId();
        if (sessionRepository.findFirstByUserIdAndStatusInAndDeletedAtIsNull(
                userId, List.of("RUNNING", "PAUSED")).isPresent()) {
            throw new ConflictException("ACTIVE_SESSION_EXISTS",
                    "An active session is already running or paused. Stop it before starting a new one.");
        }

        Instant now = Instant.now();
        ActivitySession s = new ActivitySession();
        s.setUserId(userId);
        s.setTitle(req.title().trim());
        s.setActivityId(req.activityId());
        s.setScheduleItemId(req.scheduleItemId());
        s.setTopicId(req.topicId());
        s.setPlannedMinutes(req.plannedMinutes() != null ? Math.max(0, req.plannedMinutes()) : 0);
        s.setStatus("RUNNING");
        s.setStartedAt(now);
        s.setNotes(req.notes());
        s = sessionRepository.save(s);

        recordEvent(userId, s.getId(), "START", now, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(userId, s));
    }

    @PostMapping("/{id}/pause")
    @Transactional
    public SessionResponse pause(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        ActivitySession s = findOwned(userId, id);
        if (!"RUNNING".equals(s.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STATE", "Only a running session can be paused.");
        }
        Instant now = Instant.now();
        recordEvent(userId, s.getId(), "PAUSE", now, null);
        recompute(userId, s, now);
        s.setStatus("PAUSED");
        return toResponse(userId, sessionRepository.save(s));
    }

    @PostMapping("/{id}/resume")
    @Transactional
    public SessionResponse resume(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        ActivitySession s = findOwned(userId, id);
        if (!"PAUSED".equals(s.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STATE", "Only a paused session can be resumed.");
        }
        Instant now = Instant.now();
        recordEvent(userId, s.getId(), "RESUME", now, null);
        recompute(userId, s, now);
        s.setStatus("RUNNING");
        return toResponse(userId, sessionRepository.save(s));
    }

    @PostMapping("/{id}/stop")
    @Transactional
    public SessionResponse stop(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        ActivitySession s = findOwned(userId, id);
        if ("STOPPED".equals(s.getStatus())) {
            return toResponse(userId, s);
        }
        Instant now = Instant.now();
        recordEvent(userId, s.getId(), "STOP", now, null);
        recompute(userId, s, now);
        s.setStatus("STOPPED");
        s.setEndedAt(now);
        return toResponse(userId, sessionRepository.save(s));
    }

    @PostMapping("/manual")
    @Transactional
    public ResponseEntity<SessionResponse> manual(@Valid @RequestBody ManualSessionRequest req) {
        UUID userId = currentUserProvider.getUserId();
        ActivitySession s = new ActivitySession();
        s.setUserId(userId);
        s.setTitle(req.title().trim());
        s.setActivityId(req.activityId());
        s.setTopicId(req.topicId());
        s.setStatus("STOPPED");
        s.setStartedAt(req.startedAt());
        s.setEndedAt(req.startedAt().plusSeconds(req.durationMinutes() * 60L));
        s.setActiveSeconds(req.durationMinutes() * 60L);
        s.setPlannedMinutes(req.plannedMinutes() != null ? req.plannedMinutes() : req.durationMinutes());
        s.setManualEntry(true);
        s.setNotes(req.notes());
        s = sessionRepository.save(s);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(userId, s));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<SessionResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID userId = currentUserProvider.getUserId();
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                sessionRepository.findByUserIdAndDeletedAtIsNullOrderByStartedAtDesc(
                        userId, PageRequest.of(Math.max(page, 0), safeSize)
                ).map(s -> toResponse(userId, s))
        );
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        ActivitySession s = findOwned(currentUserProvider.getUserId(), id);
        s.setDeletedAt(Instant.now());
        sessionRepository.save(s);
        return ResponseEntity.noContent().build();
    }

    private ActivitySession findOwned(UUID userId, UUID id) {
        return sessionRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found."));
    }

    private void recordEvent(UUID userId, UUID sessionId, String type, Instant at, String notes) {
        SessionEvent ev = new SessionEvent();
        ev.setUserId(userId);
        ev.setSessionId(sessionId);
        ev.setEventType(type);
        ev.setEventAt(at);
        ev.setNotes(notes);
        eventRepository.save(ev);
    }

    private void recompute(UUID userId, ActivitySession s, Instant asOf) {
        List<SessionEvent> events = eventRepository.findBySessionIdAndUserIdOrderByEventAtAscCreatedAtAsc(
                s.getId(), userId
        );
        SessionDurationCalculator.Totals t = SessionDurationCalculator.calculate(events, asOf);
        s.setActiveSeconds(t.activeSeconds());
        s.setPausedSeconds(t.pausedSeconds());
        s.setInterruptionCount(t.interruptions());
    }

    private SessionResponse toResponse(UUID userId, ActivitySession s) {
        Instant now = Instant.now();
        long active = s.getActiveSeconds();
        long paused = s.getPausedSeconds();
        int interruptions = s.getInterruptionCount();
        if (!s.isManualEntry() && !"STOPPED".equals(s.getStatus())) {
            List<SessionEvent> events = eventRepository.findBySessionIdAndUserIdOrderByEventAtAscCreatedAtAsc(
                    s.getId(), userId
            );
            SessionDurationCalculator.Totals t = SessionDurationCalculator.calculate(events, now);
            active = t.activeSeconds();
            paused = t.pausedSeconds();
            interruptions = t.interruptions();
        }
        return new SessionResponse(
                s.getId(), s.getActivityId(), s.getScheduleItemId(), s.getTopicId(),
                s.getTitle(), s.getStatus(), s.getStartedAt(), s.getEndedAt(),
                s.getPlannedMinutes(), active, paused, interruptions, s.isManualEntry(), s.getNotes(), now
        );
    }
}

