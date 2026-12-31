package com.orbit.fitness;

import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/fitness")
public class FitnessController {

    private final WorkoutPlanRepository planRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final WorkoutSetRepository setRepository;
    private final BodyMeasurementRepository measurementRepository;
    private final CurrentUserProvider currentUserProvider;

    public FitnessController(
            WorkoutPlanRepository planRepository,
            ExerciseRepository exerciseRepository,
            WorkoutSessionRepository sessionRepository,
            WorkoutSetRepository setRepository,
            BodyMeasurementRepository measurementRepository,
            CurrentUserProvider currentUserProvider
    ) {
        this.planRepository = planRepository;
        this.exerciseRepository = exerciseRepository;
        this.sessionRepository = sessionRepository;
        this.setRepository = setRepository;
        this.measurementRepository = measurementRepository;
        this.currentUserProvider = currentUserProvider;
    }

    public record PlanRequest(@NotBlank String name, String splitType, String description) {}
    public record ExerciseRequest(@NotBlank String name, @NotBlank String muscleGroup, String description) {}
    public record SessionRequest(
            UUID planId, @NotNull LocalDate workoutDate, @NotBlank String title,
            String muscleGroup, @Min(1) Integer durationMinutes, String notes
    ) {}
    public record SetRequest(
            @NotNull UUID exerciseId, Integer setNumber, @Min(0) int reps,
            double weightKg, Integer durationSeconds, Integer restSeconds, String notes
    ) {}
    public record SessionWithSets(WorkoutSession session, List<WorkoutSet> sets) {}
    public record MeasurementRequest(
            @NotNull LocalDate measuredDate, Double weightKg, Double heightCm,
            Double chestCm, Double waistCm, Double shouldersCm, Double armsCm, String notes
    ) {}

    // Plans / splits
    @GetMapping("/plans")
    public List<WorkoutPlan> listPlans() {
        return planRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/plans")
    public ResponseEntity<WorkoutPlan> createPlan(@Valid @RequestBody PlanRequest req) {
        WorkoutPlan p = new WorkoutPlan();
        p.setUserId(currentUserProvider.getUserId());
        p.setName(req.name().trim());
        p.setSplitType(req.splitType() != null && !req.splitType().isBlank() ? req.splitType() : "PPL");
        p.setDescription(req.description());
        return ResponseEntity.status(HttpStatus.CREATED).body(planRepository.save(p));
    }

    @DeleteMapping("/plans/{id}")
    @Transactional
    public ResponseEntity<Void> deletePlan(@PathVariable UUID id) {
        WorkoutPlan p = planRepository.findByIdAndUserIdAndDeletedAtIsNull(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found."));
        p.setDeletedAt(Instant.now());
        planRepository.save(p);
        return ResponseEntity.noContent().build();
    }

    // Exercise library
    @GetMapping("/exercises")
    public List<Exercise> listExercises() {
        return exerciseRepository.findByUserIdAndDeletedAtIsNullOrderByMuscleGroupAscNameAsc(currentUserProvider.getUserId());
    }

    @PostMapping("/exercises")
    public ResponseEntity<Exercise> createExercise(@Valid @RequestBody ExerciseRequest req) {
        Exercise e = new Exercise();
        e.setUserId(currentUserProvider.getUserId());
        e.setName(req.name().trim());
        e.setMuscleGroup(req.muscleGroup().trim());
        e.setDescription(req.description());
        e.setCustom(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(exerciseRepository.save(e));
    }

    @DeleteMapping("/exercises/{id}")
    @Transactional
    public ResponseEntity<Void> deleteExercise(@PathVariable UUID id) {
        Exercise e = exerciseRepository.findByIdAndUserIdAndDeletedAtIsNull(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found."));
        e.setDeletedAt(Instant.now());
        exerciseRepository.save(e);
        return ResponseEntity.noContent().build();
    }

    // Workout sessions & sets (with automatic PR detection)
    @GetMapping("/sessions")
    public List<SessionWithSets> listSessions() {
        UUID userId = currentUserProvider.getUserId();
        return sessionRepository.findByUserIdAndDeletedAtIsNullOrderByWorkoutDateDescCreatedAtDesc(userId)
                .stream()
                .map(s -> new SessionWithSets(s, setRepository.findBySessionIdAndUserIdOrderBySetNumberAscCreatedAtAsc(s.getId(), userId)))
                .toList();
    }

    @PostMapping("/sessions")
    public ResponseEntity<WorkoutSession> createSession(@Valid @RequestBody SessionRequest req) {
        WorkoutSession s = new WorkoutSession();
        s.setUserId(currentUserProvider.getUserId());
        s.setPlanId(req.planId());
        s.setWorkoutDate(req.workoutDate());
        s.setTitle(req.title().trim());
        s.setMuscleGroup(req.muscleGroup());
        s.setDurationMinutes(req.durationMinutes() != null ? req.durationMinutes() : 60);
        s.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionRepository.save(s));
    }

    @PostMapping("/sessions/{sessionId}/sets")
    @Transactional
    public ResponseEntity<WorkoutSet> addSet(@PathVariable UUID sessionId, @Valid @RequestBody SetRequest req) {
        UUID userId = currentUserProvider.getUserId();
        sessionRepository.findByIdAndUserIdAndDeletedAtIsNull(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found."));
        exerciseRepository.findByIdAndUserIdAndDeletedAtIsNull(req.exerciseId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found."));

        // Automatic PR detection: beats previous max (weightKg * reps) or max weightKg for this exercise
        List<WorkoutSet> previous = setRepository.findByUserIdAndExerciseIdOrderByCreatedAtDesc(userId, req.exerciseId());
        double currentBestWeight = previous.stream().mapToDouble(WorkoutSet::getWeightKg).max().orElse(0.0);
        double currentBestVolume = previous.stream().mapToDouble(s -> s.getWeightKg() * s.getReps()).max().orElse(0.0);
        double thisVolume = req.weightKg() * req.reps();
        boolean isPr = (req.weightKg() > 0 && req.weightKg() > currentBestWeight)
                || (thisVolume > 0 && thisVolume > currentBestVolume);

        WorkoutSet ws = new WorkoutSet();
        ws.setUserId(userId);
        ws.setSessionId(sessionId);
        ws.setExerciseId(req.exerciseId());
        ws.setSetNumber(req.setNumber() != null ? req.setNumber()
                : setRepository.findBySessionIdAndUserIdOrderBySetNumberAscCreatedAtAsc(sessionId, userId).size() + 1);
        ws.setReps(req.reps());
        ws.setWeightKg(req.weightKg());
        ws.setDurationSeconds(req.durationSeconds());
        ws.setRestSeconds(req.restSeconds());
        ws.setPr(isPr);
        ws.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(setRepository.save(ws));
    }

    @GetMapping("/exercises/{exerciseId}/history")
    public List<WorkoutSet> exerciseHistory(@PathVariable UUID exerciseId) {
        UUID userId = currentUserProvider.getUserId();
        exerciseRepository.findByIdAndUserIdAndDeletedAtIsNull(exerciseId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found."));
        return setRepository.findByUserIdAndExerciseIdOrderByCreatedAtDesc(userId, exerciseId);
    }

    @GetMapping("/prs")
    public List<WorkoutSet> listPrs() {
        return setRepository.findByUserIdAndPrTrueOrderByCreatedAtDesc(currentUserProvider.getUserId());
    }

    // Body measurements
    @GetMapping("/body-measurements")
    public List<BodyMeasurement> listMeasurements() {
        return measurementRepository.findByUserIdOrderByMeasuredDateDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/body-measurements")
    public ResponseEntity<BodyMeasurement> addMeasurement(@Valid @RequestBody MeasurementRequest req) {
        BodyMeasurement bm = new BodyMeasurement();
        bm.setUserId(currentUserProvider.getUserId());
        bm.setMeasuredDate(req.measuredDate());
        bm.setWeightKg(req.weightKg());
        bm.setHeightCm(req.heightCm());
        bm.setChestCm(req.chestCm());
        bm.setWaistCm(req.waistCm());
        bm.setShouldersCm(req.shouldersCm());
        bm.setArmsCm(req.armsCm());
        bm.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(measurementRepository.save(bm));
    }

    @DeleteMapping("/body-measurements/{id}")
    public ResponseEntity<Void> deleteMeasurement(@PathVariable UUID id) {
        BodyMeasurement bm = measurementRepository.findByIdAndUserId(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Measurement not found."));
        measurementRepository.delete(bm);
        return ResponseEntity.noContent().build();
    }
}

