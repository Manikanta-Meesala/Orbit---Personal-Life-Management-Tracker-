package com.orbit.scheduling;

import com.orbit.common.security.CurrentUserProvider;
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
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SchedulingController {

    private final SchedulingService schedulingService;
    private final CurrentUserProvider currentUserProvider;

    public SchedulingController(SchedulingService schedulingService, CurrentUserProvider currentUserProvider) {
        this.schedulingService = schedulingService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/scheduling/preferences")
    public SchedulingDtos.SchedulePreferencesDto getPreferences() {
        return schedulingService.getPreferences(currentUserProvider.getUserId());
    }

    @PutMapping("/scheduling/preferences")
    public SchedulingDtos.SchedulePreferencesDto updatePreferences(
            @Valid @RequestBody SchedulingDtos.SchedulePreferencesDto dto
    ) {
        return schedulingService.updatePreferences(currentUserProvider.getUserId(), dto);
    }

    @GetMapping("/scheduling/fixed-commitments")
    public List<SchedulingDtos.FixedCommitmentResponse> listFixed() {
        return schedulingService.listFixed(currentUserProvider.getUserId());
    }

    @PostMapping("/scheduling/fixed-commitments")
    public ResponseEntity<SchedulingDtos.FixedCommitmentResponse> createFixed(
            @Valid @RequestBody SchedulingDtos.FixedCommitmentRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(schedulingService.createFixed(currentUserProvider.getUserId(), req));
    }

    @PutMapping("/scheduling/fixed-commitments/{id}")
    public SchedulingDtos.FixedCommitmentResponse updateFixed(
            @PathVariable UUID id,
            @Valid @RequestBody SchedulingDtos.FixedCommitmentRequest req
    ) {
        return schedulingService.updateFixed(currentUserProvider.getUserId(), id, req);
    }

    @DeleteMapping("/scheduling/fixed-commitments/{id}")
    public ResponseEntity<Void> deleteFixed(@PathVariable UUID id) {
        schedulingService.deleteFixed(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/schedules/generate")
    public SchedulingDtos.DailyScheduleResponse generate(
            @Valid @RequestBody SchedulingDtos.GenerateScheduleRequest req
    ) {
        return schedulingService.generateDaily(currentUserProvider.getUserId(), req.date(), req.strategy());
    }

    @GetMapping("/schedules/daily")
    public SchedulingDtos.DailyScheduleResponse getDaily(@RequestParam LocalDate date) {
        return schedulingService.getDaily(currentUserProvider.getUserId(), date);
    }

    @GetMapping("/schedules/weekly")
    public List<SchedulingDtos.DailyScheduleResponse> getWeekly(@RequestParam LocalDate start) {
        return schedulingService.getWeekly(currentUserProvider.getUserId(), start);
    }

    @GetMapping("/schedules/monthly")
    public List<SchedulingDtos.DailyScheduleResponse> getMonthly(@RequestParam String month) {
        return schedulingService.getMonthly(currentUserProvider.getUserId(), YearMonth.parse(month));
    }

    @PostMapping("/schedules/{scheduleId}/items")
    public ResponseEntity<SchedulingDtos.ScheduleItemResponse> addItem(
            @PathVariable UUID scheduleId,
            @Valid @RequestBody SchedulingDtos.ScheduleItemCreateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(schedulingService.addItem(currentUserProvider.getUserId(), scheduleId, req));
    }

    @PostMapping("/schedules/daily/items")
    public ResponseEntity<SchedulingDtos.ScheduleItemResponse> quickAddDailyItem(
            @RequestParam LocalDate date,
            @Valid @RequestBody SchedulingDtos.ScheduleItemCreateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(schedulingService.ensureDailyAndAddItem(currentUserProvider.getUserId(), date, req));
    }

    @PutMapping("/schedule-items/{id}")
    public SchedulingDtos.ScheduleItemResponse updateItem(
            @PathVariable UUID id,
            @Valid @RequestBody SchedulingDtos.ScheduleItemUpdateRequest req
    ) {
        return schedulingService.updateItem(currentUserProvider.getUserId(), id, req);
    }

    @DeleteMapping("/schedule-items/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable UUID id) {
        schedulingService.deleteItem(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/schedules/detect-conflicts")
    public List<SchedulingDtos.ConflictDto> detectConflicts(@RequestParam LocalDate date) {
        return schedulingService.detectConflicts(currentUserProvider.getUserId(), date);
    }

    @PostMapping("/schedules/reschedule-suggestions")
    public List<SchedulingDtos.RescheduleSuggestionDto> suggestReschedule(@RequestParam LocalDate date) {
        return schedulingService.suggestReschedule(currentUserProvider.getUserId(), date);
    }

    @PostMapping("/schedules/apply-reschedule")
    public List<SchedulingDtos.ScheduleItemResponse> applyReschedule(
            @RequestBody SchedulingDtos.ApplyRescheduleRequest req
    ) {
        return schedulingService.applyReschedule(currentUserProvider.getUserId(), req);
    }
}

