package com.orbit.habits;

import com.orbit.common.security.CurrentUserProvider;
import com.orbit.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/habits")
public class HabitController {

    private final HabitService habitService;
    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    public HabitController(HabitService habitService, UserService userService, CurrentUserProvider currentUserProvider) {
        this.habitService = habitService;
        this.userService = userService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<HabitDtos.HabitResponse> list(
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(required = false) LocalDate date
    ) {
        UUID userId = currentUserProvider.getUserId();
        return habitService.list(userId, includeArchived, effectiveDate(userId, date));
    }

    @GetMapping("/today")
    public List<HabitDtos.HabitResponse> today(@RequestParam(required = false) LocalDate date) {
        UUID userId = currentUserProvider.getUserId();
        return habitService.list(userId, false, effectiveDate(userId, date));
    }

    @GetMapping("/{id}")
    public HabitDtos.HabitResponse get(@PathVariable UUID id, @RequestParam(required = false) LocalDate date) {
        UUID userId = currentUserProvider.getUserId();
        return habitService.get(userId, id, effectiveDate(userId, date));
    }

    @PostMapping
    public ResponseEntity<HabitDtos.HabitResponse> create(@Valid @RequestBody HabitDtos.HabitRequest request) {
        UUID userId = currentUserProvider.getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(habitService.create(userId, request, effectiveDate(userId, null)));
    }

    @PutMapping("/{id}")
    public HabitDtos.HabitResponse update(@PathVariable UUID id, @Valid @RequestBody HabitDtos.HabitRequest request) {
        UUID userId = currentUserProvider.getUserId();
        return habitService.update(userId, id, request, effectiveDate(userId, null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        habitService.delete(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/logs")
    public HabitDtos.HabitLogResponse log(@PathVariable UUID id, @Valid @RequestBody HabitDtos.HabitLogRequest request) {
        return habitService.log(currentUserProvider.getUserId(), id, request);
    }

    @GetMapping("/{id}/history")
    public List<HabitDtos.HabitLogResponse> history(@PathVariable UUID id) {
        return habitService.getHistory(currentUserProvider.getUserId(), id);
    }

    private LocalDate effectiveDate(UUID userId, LocalDate provided) {
        if (provided != null) return provided;
        String tz = userService.getPreferences(userId).timezone();
        return LocalDate.now(ZoneId.of(tz));
    }
}

