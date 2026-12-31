package com.orbit.wellness;

import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.security.CurrentUserProvider;
import com.orbit.user.UserModuleRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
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
@RequestMapping("/api/v1/wellness")
public class WellnessController {

    private final MeditationRecordRepository meditationRepo;
    private final JournalEntryRepository journalRepo;
    private final SpiritualRecordRepository spiritualRepo;
    private final VocabularyEntryRepository vocabRepo;
    private final EnglishPracticeRepository englishRepo;
    private final BookRepository bookRepo;
    private final ReadingRecordRepository readingRepo;
    private final UserModuleRepository moduleRepo;
    private final CurrentUserProvider currentUserProvider;

    public WellnessController(
            MeditationRecordRepository meditationRepo,
            JournalEntryRepository journalRepo,
            SpiritualRecordRepository spiritualRepo,
            VocabularyEntryRepository vocabRepo,
            EnglishPracticeRepository englishRepo,
            BookRepository bookRepo,
            ReadingRecordRepository readingRepo,
            UserModuleRepository moduleRepo,
            CurrentUserProvider currentUserProvider
    ) {
        this.meditationRepo = meditationRepo;
        this.journalRepo = journalRepo;
        this.spiritualRepo = spiritualRepo;
        this.vocabRepo = vocabRepo;
        this.englishRepo = englishRepo;
        this.bookRepo = bookRepo;
        this.readingRepo = readingRepo;
        this.moduleRepo = moduleRepo;
        this.currentUserProvider = currentUserProvider;
    }

    public record TimedRecordRequest(@NotNull LocalDate sessionDate, String activityType, @Min(1) int durationMinutes, String notes) {}
    public record JournalRequest(@NotNull LocalDate entryDate, String title, @NotBlank String content, String mood) {}
    public record VocabRequest(@NotBlank String word, @NotBlank String meaning, String example, Boolean mastered, LocalDate learnedDate) {}
    public record EnglishPracticeRequest(@NotNull LocalDate practiceDate, @NotBlank String skillType, @Min(1) int durationMinutes, @Min(1) @Max(5) Integer confidenceRating, String notes) {}
    public record BookRequest(@NotBlank String title, String author, Integer totalPages, Integer pagesRead, String status, String notes) {}
    public record ReadingSessionRequest(@NotNull LocalDate sessionDate, @Min(0) int pagesRead, @Min(0) int durationMinutes, String notes) {}

    // Meditation
    @GetMapping("/meditation")
    public List<MeditationRecord> listMeditation() {
        return meditationRepo.findByUserIdOrderBySessionDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/meditation")
    public ResponseEntity<MeditationRecord> addMeditation(@Valid @RequestBody TimedRecordRequest req) {
        MeditationRecord r = new MeditationRecord();
        r.setUserId(currentUserProvider.getUserId());
        r.setSessionDate(req.sessionDate());
        r.setActivityType(req.activityType() != null && !req.activityType().isBlank() ? req.activityType() : "MEDITATION");
        r.setDurationMinutes(req.durationMinutes());
        r.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(meditationRepo.save(r));
    }

    @DeleteMapping("/meditation/{id}")
    public ResponseEntity<Void> deleteMeditation(@PathVariable UUID id) {
        MeditationRecord r = meditationRepo.findByIdAndUserId(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Meditation record not found."));
        meditationRepo.delete(r);
        return ResponseEntity.noContent().build();
    }

    // Private Journal (strictly owner-scoped)
    @GetMapping("/journal")
    public List<JournalEntry> listJournal() {
        return journalRepo.findByUserIdAndDeletedAtIsNullOrderByEntryDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @GetMapping("/journal/{id}")
    public JournalEntry getJournal(@PathVariable UUID id) {
        return journalRepo.findByIdAndUserIdAndDeletedAtIsNull(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
    }

    @PostMapping("/journal")
    public ResponseEntity<JournalEntry> addJournal(@Valid @RequestBody JournalRequest req) {
        JournalEntry e = new JournalEntry();
        e.setUserId(currentUserProvider.getUserId());
        e.setEntryDate(req.entryDate());
        e.setTitle(req.title());
        e.setContent(req.content());
        e.setMood(req.mood());
        return ResponseEntity.status(HttpStatus.CREATED).body(journalRepo.save(e));
    }

    @DeleteMapping("/journal/{id}")
    @Transactional
    public ResponseEntity<Void> deleteJournal(@PathVariable UUID id) {
        JournalEntry e = journalRepo.findByIdAndUserIdAndDeletedAtIsNull(id, currentUserProvider.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
        e.setDeletedAt(Instant.now());
        journalRepo.save(e);
        return ResponseEntity.noContent().build();
    }

    // Optional Spiritual Module (respects user toggle; belief-neutral)
    @GetMapping("/spiritual")
    public List<SpiritualRecord> listSpiritual() {
        UUID userId = currentUserProvider.getUserId();
        ensureSpiritualEnabled(userId);
        return spiritualRepo.findByUserIdOrderBySessionDateDescCreatedAtDesc(userId);
    }

    @PostMapping("/spiritual")
    public ResponseEntity<SpiritualRecord> addSpiritual(@Valid @RequestBody TimedRecordRequest req) {
        UUID userId = currentUserProvider.getUserId();
        ensureSpiritualEnabled(userId);
        SpiritualRecord r = new SpiritualRecord();
        r.setUserId(userId);
        r.setSessionDate(req.sessionDate());
        r.setActivityType(req.activityType() != null && !req.activityType().isBlank() ? req.activityType() : "REFLECTION");
        r.setDurationMinutes(req.durationMinutes());
        r.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(spiritualRepo.save(r));
    }

    @DeleteMapping("/spiritual/{id}")
    public ResponseEntity<Void> deleteSpiritual(@PathVariable UUID id) {
        UUID userId = currentUserProvider.getUserId();
        ensureSpiritualEnabled(userId);
        SpiritualRecord r = spiritualRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found."));
        spiritualRepo.delete(r);
        return ResponseEntity.noContent().build();
    }

    // English Vocabulary & Practice
    @GetMapping("/vocabulary")
    public List<VocabularyEntry> listVocab() {
        return vocabRepo.findByUserIdOrderByLearnedDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/vocabulary")
    public ResponseEntity<VocabularyEntry> addVocab(@Valid @RequestBody VocabRequest req) {
        VocabularyEntry v = new VocabularyEntry();
        v.setUserId(currentUserProvider.getUserId());
        v.setWord(req.word().trim());
        v.setMeaning(req.meaning().trim());
        v.setExample(req.example());
        v.setMastered(Boolean.TRUE.equals(req.mastered()));
        v.setLearnedDate(req.learnedDate() != null ? req.learnedDate() : LocalDate.now());
        return ResponseEntity.status(HttpStatus.CREATED).body(vocabRepo.save(v));
    }

    @GetMapping("/english-practice")
    public List<EnglishPracticeRecord> listEnglishPractice() {
        return englishRepo.findByUserIdOrderByPracticeDateDescCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/english-practice")
    public ResponseEntity<EnglishPracticeRecord> addEnglishPractice(@Valid @RequestBody EnglishPracticeRequest req) {
        EnglishPracticeRecord r = new EnglishPracticeRecord();
        r.setUserId(currentUserProvider.getUserId());
        r.setPracticeDate(req.practiceDate());
        r.setSkillType(req.skillType());
        r.setDurationMinutes(req.durationMinutes());
        r.setConfidenceRating(req.confidenceRating());
        r.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(englishRepo.save(r));
    }

    // Books & Reading
    @GetMapping("/books")
    public List<Book> listBooks() {
        return bookRepo.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(currentUserProvider.getUserId());
    }

    @PostMapping("/books")
    public ResponseEntity<Book> addBook(@Valid @RequestBody BookRequest req) {
        Book b = new Book();
        b.setUserId(currentUserProvider.getUserId());
        b.setTitle(req.title().trim());
        b.setAuthor(req.author());
        b.setTotalPages(req.totalPages() != null ? req.totalPages() : 0);
        b.setPagesRead(req.pagesRead() != null ? req.pagesRead() : 0);
        b.setStatus(req.status() != null ? req.status() : "READING");
        b.setStartDate(LocalDate.now());
        b.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(bookRepo.save(b));
    }

    @PostMapping("/books/{bookId}/sessions")
    @Transactional
    public ResponseEntity<ReadingRecord> logReading(
            @PathVariable UUID bookId,
            @Valid @RequestBody ReadingSessionRequest req
    ) {
        UUID userId = currentUserProvider.getUserId();
        Book b = bookRepo.findByIdAndUserIdAndDeletedAtIsNull(bookId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found."));
        ReadingRecord rr = new ReadingRecord();
        rr.setUserId(userId);
        rr.setBookId(bookId);
        rr.setSessionDate(req.sessionDate());
        rr.setPagesRead(req.pagesRead());
        rr.setDurationMinutes(req.durationMinutes());
        rr.setNotes(req.notes());
        rr = readingRepo.save(rr);

        b.setPagesRead(b.getPagesRead() + req.pagesRead());
        if (b.getTotalPages() > 0 && b.getPagesRead() >= b.getTotalPages()) {
            b.setStatus("COMPLETED");
            b.setEndDate(req.sessionDate());
        }
        bookRepo.save(b);
        return ResponseEntity.status(HttpStatus.CREATED).body(rr);
    }

    private void ensureSpiritualEnabled(UUID userId) {
        boolean enabled = moduleRepo.findByUserIdAndModuleKey(userId, "spiritual")
                .map(m -> m.isEnabled())
                .orElse(true);
        if (!enabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "MODULE_DISABLED",
                    "The optional Spiritual module is disabled in Settings.");
        }
    }
}

