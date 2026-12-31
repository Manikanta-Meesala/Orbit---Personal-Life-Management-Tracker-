package com.orbit.activities;

import com.orbit.common.dto.PageResponse;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ActivityController {

    private final ActivityService activityService;
    private final CurrentUserProvider currentUserProvider;

    public ActivityController(ActivityService activityService, CurrentUserProvider currentUserProvider) {
        this.activityService = activityService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/activities")
    public PageResponse<ActivityDtos.ActivityResponse> list(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID lifeAreaId,
            @RequestParam(required = false) UUID goalId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return activityService.search(currentUserProvider.getUserId(), date, status, lifeAreaId, goalId, page, size);
    }

    @GetMapping("/activities/{id}")
    public ActivityDtos.ActivityResponse get(@PathVariable UUID id) {
        return activityService.get(currentUserProvider.getUserId(), id);
    }

    @PostMapping("/activities")
    public ResponseEntity<ActivityDtos.ActivityResponse> create(@Valid @RequestBody ActivityDtos.ActivityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(activityService.create(currentUserProvider.getUserId(), request));
    }

    @PutMapping("/activities/{id}")
    public ActivityDtos.ActivityResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody ActivityDtos.ActivityRequest request
    ) {
        return activityService.update(currentUserProvider.getUserId(), id, request);
    }

    @PatchMapping("/activities/{id}/status")
    public ActivityDtos.ActivityResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ActivityDtos.ActivityStatusRequest request
    ) {
        return activityService.updateStatus(currentUserProvider.getUserId(), id, request);
    }

    @DeleteMapping("/activities/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        activityService.delete(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/activity-categories")
    public List<ActivityDtos.ActivityCategoryResponse> listCategories() {
        return activityService.listCategories(currentUserProvider.getUserId());
    }

    @PostMapping("/activity-categories")
    public ResponseEntity<ActivityDtos.ActivityCategoryResponse> createCategory(
            @Valid @RequestBody ActivityDtos.ActivityCategoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(activityService.createCategory(currentUserProvider.getUserId(), request));
    }

    @GetMapping("/recurring-rules")
    public List<ActivityDtos.RecurringRuleResponse> listRules() {
        return activityService.listRecurringRules(currentUserProvider.getUserId());
    }

    @PostMapping("/recurring-rules")
    public ResponseEntity<ActivityDtos.RecurringRuleResponse> createRule(
            @Valid @RequestBody ActivityDtos.RecurringRuleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(activityService.createRecurringRule(currentUserProvider.getUserId(), request));
    }

    @PutMapping("/recurring-rules/{id}")
    public ActivityDtos.RecurringRuleResponse updateRule(
            @PathVariable UUID id,
            @Valid @RequestBody ActivityDtos.RecurringRuleRequest request
    ) {
        return activityService.updateRecurringRule(currentUserProvider.getUserId(), id, request);
    }

    @DeleteMapping("/recurring-rules/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable UUID id) {
        activityService.deleteRecurringRule(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}

