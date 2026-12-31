package com.orbit.revision;

import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import com.orbit.roadmaps.TopicRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class RevisionController {

    private final RevisionRecordRepository revisionRepo;
    private final PracticeRecordRepository practiceRepo;
    private final TopicRepository topicRepo;
    private final CurrentUserProvider currentUserProvider;

    public RevisionController(
            RevisionRecordRepository revisionRepo,
            PracticeRecordRepository practiceRepo,
            TopicRepository topicRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.revisionRepo = revisionRepo;
        this.practiceRepo = practiceRepo;
        this.topicRepo = topicRepo;
        this.currentUserProvider = currentUserProvider;
    }

    public record RevisionRequest(
            @NotNull UUID topicId,
            LocalDate revisedDate,
            @Min(1) @Max(5) int confidenceRating,
            Integer customIntervalDays,
            Integer durationMinutes,
            String notes
    ) {}

    public record PracticeRequest(
            UUID topicId,
            UUID roadmapId,
            String practiceType,
            LocalDate practiceDate,
            @Min(0) int totalQuestions,
            @Min(0) int correctAnswers,
            @Min(0) int incorrectAnswers,
            Integer durationMinutes,
            String notes
    ) {}

    public record PracticeStatsResponse(
            int totalSessions,
            int totalQuestions,
            int totalCorrect,
            double overallAccuracyPct,
            int totalMinutes
    ) {}

    @GetMapping("/revision/due")
    public List<RevisionRecord> due(@RequestParam(required = false) LocalDate date) {
        LocalDate ref = date != null ? date : LocalDate.now();
        return revisionRepo.findByUserIdAndNextReviewDateLessThanEqualOrderByNextReviewDateAsc(
                currentUserProvider.getUserId(), ref
        );
    }

    @GetMapping("/revision/history")
    public List<RevisionRecord> history() {
        return revisionRepo.findByUserIdOrderByRevisedDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/revision/records")
    @Transactional
    public ResponseEntity<RevisionRecord> recordRevision(@Valid @RequestBody RevisionRequest req) {
        UUID userId = currentUserProvider.getUserId();
        topicRepo.findByIdAndUserId(req.topicId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found."));

        int prevCount = (int) revisionRepo.countByTopicIdAndUserId(req.topicId(), userId);
        LocalDate date = req.revisedDate() != null ? req.revisedDate() : LocalDate.now();
        SpacedRepetitionScheduler.ScheduleOutcome outcome = SpacedRepetitionScheduler.next(
                date, prevCount, req.confidenceRating(), req.customIntervalDays()
        );

        RevisionRecord r = new RevisionRecord();
        r.setUserId(userId);
        r.setTopicId(req.topicId());
        r.setRevisionNumber(prevCount + 1);
        r.setRevisedDate(date);
        r.setConfidenceRating(req.confidenceRating());
        r.setIntervalDays(outcome.intervalDays());
        r.setNextReviewDate(outcome.nextReviewDate());
        r.setDurationMinutes(req.durationMinutes() != null ? Math.max(0, req.durationMinutes()) : 0);
        r.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(revisionRepo.save(r));
    }

    @GetMapping("/practice/records")
    public List<PracticeRecord> listPractice() {
        return practiceRepo.findByUserIdOrderByPracticeDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/practice/records")
    @Transactional
    public ResponseEntity<PracticeRecord> recordPractice(@Valid @RequestBody PracticeRequest req) {
        UUID userId = currentUserProvider.getUserId();
        int total = req.totalQuestions() > 0 ? req.totalQuestions() : (req.correctAnswers() + req.incorrectAnswers());
        double accuracy = total == 0 ? 0.0 : Math.round((req.correctAnswers() * 1000.0) / total) / 10.0;

        PracticeRecord p = new PracticeRecord();
        p.setUserId(userId);
        p.setTopicId(req.topicId());
        p.setRoadmapId(req.roadmapId());
        p.setPracticeType(req.practiceType() != null && !req.practiceType().isBlank() ? req.practiceType() : "PYQ");
        p.setPracticeDate(req.practiceDate() != null ? req.practiceDate() : LocalDate.now());
        p.setTotalQuestions(total);
        p.setCorrectAnswers(req.correctAnswers());
        p.setIncorrectAnswers(req.incorrectAnswers());
        p.setAccuracyPercent(accuracy);
        p.setDurationMinutes(req.durationMinutes() != null ? Math.max(0, req.durationMinutes()) : 0);
        p.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(practiceRepo.save(p));
    }

    @GetMapping("/practice/stats")
    public PracticeStatsResponse stats() {
        List<PracticeRecord> list = practiceRepo.findByUserIdOrderByPracticeDateDescCreatedAtDesc(
                currentUserProvider.getUserId()
        );
        int totalQ = list.stream().mapToInt(PracticeRecord::getTotalQuestions).sum();
        int totalC = list.stream().mapToInt(PracticeRecord::getCorrectAnswers).sum();
        int totalMin = list.stream().mapToInt(PracticeRecord::getDurationMinutes).sum();
        double acc = totalQ == 0 ? 0.0 : Math.round((totalC * 1000.0) / totalQ) / 10.0;
        return new PracticeStatsResponse(list.size(), totalQ, totalC, acc, totalMin);
    }
}

