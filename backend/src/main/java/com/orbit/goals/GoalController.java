package com.orbit.goals;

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
@RequestMapping("/api/v1/goals")
public class GoalController {

    private final GoalService goalService;
    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    public GoalController(GoalService goalService, UserService userService, CurrentUserProvider currentUserProvider) {
        this.goalService = goalService;
        this.userService = userService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<GoalDtos.GoalResponse> list(
            @RequestParam(required = false) String horizon,
            @RequestParam(required = false) String status
    ) {
        UUID userId = currentUserProvider.getUserId();
        return goalService.list(userId, horizon, status, todayFor(userId));
    }

    @GetMapping("/{id}")
    public GoalDtos.GoalResponse get(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        return goalService.get(userId, id, todayFor(userId));
    }

    @PostMapping
    public ResponseEntity<GoalDtos.GoalResponse> create(@Valid @RequestBody GoalDtos.GoalRequest request) {
        UUID userId = currentUserProvider.getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(goalService.create(userId, request, todayFor(userId)));
    }

    @PutMapping("/{id}")
    public GoalDtos.GoalResponse update(@PathVariable UUID id, @Valid @RequestBody GoalDtos.GoalRequest request) {
        UUID userId = currentUserProvider.getUserId();
        return goalService.update(userId, id, request, todayFor(userId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        goalService.delete(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/milestones")
    public ResponseEntity<GoalDtos.MilestoneResponse> addMilestone(
            @PathVariable UUID id,
            @Valid @RequestBody GoalDtos.MilestoneRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(goalService.addMilestone(currentUserProvider.getUserId(), id, request));
    }

    @PutMapping("/{id}/milestones/{milestoneId}")
    public GoalDtos.MilestoneResponse updateMilestone(
            @PathVariable UUID id,
            @PathVariable UUID milestoneId,
            @Valid @RequestBody GoalDtos.MilestoneRequest request
    ) {
        return goalService.updateMilestone(currentUserProvider.getUserId(), id, milestoneId, request);
    }

    @DeleteMapping("/{id}/milestones/{milestoneId}")
    public ResponseEntity<Void> deleteMilestone(@PathVariable UUID id, @PathVariable UUID milestoneId) {
        goalService.deleteMilestone(currentUserProvider.getUserId(), id, milestoneId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/prediction")
    public GoalDtos.GoalPredictionResponse getPrediction(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        return goalService.getPrediction(userId, id, todayFor(userId));
    }

    private LocalDate todayFor(UUID userId) {
        String tz = userService.getPreferences(userId).timezone();
        return LocalDate.now(ZoneId.of(tz));
    }
}

