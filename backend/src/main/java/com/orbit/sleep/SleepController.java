package com.orbit.sleep;

import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sleep")
public class SleepController {

    private final SleepRecordRepository sleepRepository;
    private final CurrentUserProvider currentUserProvider;

    public SleepController(SleepRecordRepository sleepRepository, CurrentUserProvider currentUserProvider) {
        this.sleepRepository = sleepRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public record SleepRequest(
            @NotNull LocalDate sleepDate,
            @NotNull Instant bedtime,
            @NotNull Instant wakeTime,
            @Min(1) @Max(5) Integer qualityRating,
            String notes
    ) {}

    public record SleepSummaryResponse(
            int recordCount,
            Double averageHours7d,
            Double averageHours30d,
            String consistencyStatus,
            Double lastNightHours
    ) {}

    @GetMapping
    public List<SleepRecord> list() {
        return sleepRepository.findByUserIdAndDeletedAtIsNullOrderBySleepDateDesc(currentUserProvider.getUserId());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<SleepRecord> create(@Valid @RequestBody SleepRequest req) {
        if (!req.wakeTime().isAfter(req.bedtime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLEEP_RANGE",
                    "Wake-up time must be after bedtime.");
        }
        int minutes = (int) Duration.between(req.bedtime(), req.wakeTime()).toMinutes();
        if (minutes > 1440) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLEEP_DURATION",
                    "Sleep duration cannot exceed 24 hours.");
        }
        SleepRecord r = new SleepRecord();
        r.setUserId(currentUserProvider.getUserId());
        r.setSleepDate(req.sleepDate());
        r.setBedtime(req.bedtime());
        r.setWakeTime(req.wakeTime());
        r.setDurationMinutes(minutes);
        r.setQualityRating(req.qualityRating());
        r.setNotes(req.notes());
        r.setSource("MANUAL");
        return ResponseEntity.status(HttpStatus.CREATED).body(sleepRepository.save(r));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        SleepRecord r = sleepRepository.findByIdAndUserIdAndDeletedAtIsNull(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Sleep record not found."));
        r.setDeletedAt(Instant.now());
        sleepRepository.save(r);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/summary")
    public SleepSummaryResponse summary(@RequestParam(required = false) LocalDate today) {
        UUID userId = currentUserProvider.getUserId();
        LocalDate ref = today != null ? today : LocalDate.now();
        List<SleepRecord> last30 = sleepRepository
                .findByUserIdAndSleepDateGreaterThanEqualAndDeletedAtIsNullOrderBySleepDateDesc(userId, ref.minusDays(29));
        if (last30.isEmpty()) {
            return new SleepSummaryResponse(0, null, null, "NO_DATA", null);
        }
        List<SleepRecord> last7 = last30.stream()
                .filter(r -> !r.getSleepDate().isBefore(ref.minusDays(6)))
                .toList();

        double avg30 = round1(last30.stream().mapToInt(SleepRecord::getDurationMinutes).average().orElse(0) / 60.0);
        Double avg7 = last7.isEmpty() ? null
                : round1(last7.stream().mapToInt(SleepRecord::getDurationMinutes).average().orElse(0) / 60.0);
        double lastHours = round1(last30.get(0).getDurationMinutes() / 60.0);

        String consistency = "INSUFFICIENT_DATA";
        if (last7.size() >= 3) {
            int min = last7.stream().mapToInt(SleepRecord::getDurationMinutes).min().orElse(0);
            int max = last7.stream().mapToInt(SleepRecord::getDurationMinutes).max().orElse(0);
            consistency = (max - min) <= 90 ? "CONSISTENT" : "INCONSISTENT";
        }
        return new SleepSummaryResponse(last30.size(), avg7, avg30, consistency, lastHours);
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}

