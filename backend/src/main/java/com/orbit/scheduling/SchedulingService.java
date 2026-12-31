package com.orbit.scheduling;

import com.orbit.activities.Activity;
import com.orbit.activities.ActivityRepository;
import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.roadmaps.Roadmap;
import com.orbit.roadmaps.RoadmapDependency;
import com.orbit.roadmaps.RoadmapDependencyRepository;
import com.orbit.roadmaps.RoadmapRepository;
import com.orbit.roadmaps.Topic;
import com.orbit.roadmaps.TopicRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SchedulingService {

    private final SchedulePreferencesRepository preferencesRepository;
    private final FixedCommitmentRepository fixedCommitmentRepository;
    private final DailyScheduleRepository dailyScheduleRepository;
    private final ScheduleItemRepository scheduleItemRepository;
    private final ActivityRepository activityRepository;
    private final RoadmapRepository roadmapRepository;
    private final TopicRepository topicRepository;
    private final RoadmapDependencyRepository dependencyRepository;

    public SchedulingService(
            SchedulePreferencesRepository preferencesRepository,
            FixedCommitmentRepository fixedCommitmentRepository,
            DailyScheduleRepository dailyScheduleRepository,
            ScheduleItemRepository scheduleItemRepository,
            ActivityRepository activityRepository,
            RoadmapRepository roadmapRepository,
            TopicRepository topicRepository,
            RoadmapDependencyRepository dependencyRepository
    ) {
        this.preferencesRepository = preferencesRepository;
        this.fixedCommitmentRepository = fixedCommitmentRepository;
        this.dailyScheduleRepository = dailyScheduleRepository;
        this.scheduleItemRepository = scheduleItemRepository;
        this.activityRepository = activityRepository;
        this.roadmapRepository = roadmapRepository;
        this.topicRepository = topicRepository;
        this.dependencyRepository = dependencyRepository;
    }

    @Transactional(readOnly = true)
    public SchedulingDtos.SchedulePreferencesDto getPreferences(UUID userId) {
        SchedulePreferences p = preferencesRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));
        return toPrefsDto(p);
    }

    @Transactional
    public SchedulingDtos.SchedulePreferencesDto updatePreferences(
            UUID userId, SchedulingDtos.SchedulePreferencesDto dto
    ) {
        SchedulePreferences p = preferencesRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));
        p.setUserId(userId);
        p.setWakeTime(dto.wakeTime());
        p.setBedTime(dto.bedTime());
        p.setMaxSessionMinutes(dto.maxSessionMinutes());
        p.setBreakMinutes(dto.breakMinutes());
        p.setDefaultStrategy(dto.defaultStrategy());
        p.setWeeklyHolidays(dto.weeklyHolidays() != null ? dto.weeklyHolidays() : "");
        p.setStudyWindowStart(dto.studyWindowStart());
        p.setStudyWindowEnd(dto.studyWindowEnd());
        p.setWorkoutWindowStart(dto.workoutWindowStart());
        p.setWorkoutWindowEnd(dto.workoutWindowEnd());
        p.setWeightPriority(dto.weightPriority());
        p.setWeightDeadline(dto.weightDeadline());
        p.setWeightMissed(dto.weightMissed());
        p.setWeightRevision(dto.weightRevision());
        p.setWeightBalance(dto.weightBalance());
        return toPrefsDto(preferencesRepository.save(p));
    }

    @Transactional(readOnly = true)
    public List<SchedulingDtos.FixedCommitmentResponse> listFixed(UUID userId) {
        return fixedCommitmentRepository.findByUserIdOrderByStartTimeAsc(userId).stream()
                .map(this::toFixedDto).toList();
    }

    @Transactional
    public SchedulingDtos.FixedCommitmentResponse createFixed(
            UUID userId, SchedulingDtos.FixedCommitmentRequest req
    ) {
        validateTimeRange(req.startTime(), req.endTime());
        FixedCommitment fc = new FixedCommitment();
        fc.setUserId(userId);
        applyFixed(fc, req);
        return toFixedDto(fixedCommitmentRepository.save(fc));
    }

    @Transactional
    public SchedulingDtos.FixedCommitmentResponse updateFixed(
            UUID userId, UUID id, SchedulingDtos.FixedCommitmentRequest req
    ) {
        validateTimeRange(req.startTime(), req.endTime());
        FixedCommitment fc = fixedCommitmentRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fixed commitment not found."));
        applyFixed(fc, req);
        return toFixedDto(fixedCommitmentRepository.save(fc));
    }

    @Transactional
    public void deleteFixed(UUID userId, UUID id) {
        FixedCommitment fc = fixedCommitmentRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fixed commitment not found."));
        fixedCommitmentRepository.delete(fc);
    }

    @Transactional
    public SchedulingDtos.DailyScheduleResponse generateDaily(
            UUID userId, LocalDate date, String requestedStrategy
    ) {
        SchedulePreferences prefs = preferencesRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));
        String strategy = (requestedStrategy != null && !requestedStrategy.isBlank())
                ? requestedStrategy : prefs.getDefaultStrategy();

        DailySchedule schedule = dailyScheduleRepository.findByUserIdAndScheduleDate(userId, date)
                .orElseGet(() -> {
                    DailySchedule ds = new DailySchedule();
                    ds.setUserId(userId);
                    ds.setScheduleDate(date);
                    return ds;
                });
        schedule.setStrategy(strategy);
        schedule.setGeneratedAt(Instant.now());
        schedule = dailyScheduleRepository.save(schedule);

        // Preserve locked, user-created, completed, partial, or in-progress items
        List<ScheduleItem> existing = scheduleItemRepository
                .findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(
                        schedule.getId(), userId
                );

        List<ScheduleItem> preserved = new ArrayList<>();
        List<ScheduleItem> removableEngine = new ArrayList<>();
        for (ScheduleItem item : existing) {
            boolean protect = item.isLocked()
                    || "USER".equals(item.getGeneratedBy())
                    || "COMPLETED".equals(item.getStatus())
                    || "IN_PROGRESS".equals(item.getStatus())
                    || "PARTIAL".equals(item.getStatus());
            if (protect) {
                preserved.add(item);
            } else {
                removableEngine.add(item);
            }
        }
        // Soft-remove only unlocked, unstarted engine-generated items
        Instant now = Instant.now();
        for (ScheduleItem item : removableEngine) {
            item.setDeletedAt(now);
            scheduleItemRepository.save(item);
        }

        // Materialize active fixed commitments for this day if not already present
        Set<String> existingFixedTitles = preserved.stream()
                .filter(i -> "FIXED".equals(i.getSourceType()))
                .map(ScheduleItem::getTitle)
                .collect(Collectors.toSet());

        List<FixedCommitment> fixedForDay = fixedCommitmentRepository.findByUserIdAndActiveTrueOrderByStartTimeAsc(userId)
                .stream()
                .filter(fc -> SchedulingEngine.dayMatches(fc.getDaysOfWeek(), date))
                .toList();

        for (FixedCommitment fc : fixedForDay) {
            if (!existingFixedTitles.contains(fc.getTitle())) {
                ScheduleItem fixedItem = new ScheduleItem();
                fixedItem.setUserId(userId);
                fixedItem.setDailyScheduleId(schedule.getId());
                fixedItem.setLifeAreaId(fc.getLifeAreaId());
                fixedItem.setTitle(fc.getTitle());
                fixedItem.setCategory(fc.getCategory());
                fixedItem.setStartTime(fc.getStartTime());
                fixedItem.setEndTime(fc.getEndTime());
                fixedItem.setPlannedMinutes((int) ChronoUnit.MINUTES.between(fc.getStartTime(), fc.getEndTime()));
                fixedItem.setPriority("CRITICAL");
                fixedItem.setStatus("PLANNED");
                fixedItem.setSourceType("FIXED");
                fixedItem.setGeneratedBy("ENGINE");
                fixedItem.setLocked(true);
                fixedItem.setReason("Protected fixed commitment");
                preserved.add(scheduleItemRepository.save(fixedItem));
            }
        }

        // Build protected intervals
        List<SchedulingEngine.TimeInterval> busy = preserved.stream()
                .map(i -> new SchedulingEngine.TimeInterval(i.getStartTime(), i.getEndTime()))
                .toList();

        // Collect candidates (activities for date + next uncompleted roadmap topics)
        Set<UUID> alreadyScheduledActivityIds = preserved.stream()
                .map(ScheduleItem::getActivityId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Set<UUID> alreadyScheduledTopicIds = preserved.stream()
                .map(ScheduleItem::getTopicId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        List<SchedulingEngine.Candidate> candidates = collectCandidates(
                userId, date, alreadyScheduledActivityIds, alreadyScheduledTopicIds
        );

        SchedulingEngine.EngineResult result = SchedulingEngine.generate(date, strategy, prefs, busy, candidates);

        int order = preserved.size();
        for (SchedulingEngine.PlacedBlock block : result.placed()) {
            ScheduleItem item = new ScheduleItem();
            item.setUserId(userId);
            item.setDailyScheduleId(schedule.getId());
            item.setActivityId(block.activityId());
            item.setTopicId(block.topicId());
            item.setLifeAreaId(block.lifeAreaId());
            item.setTitle(block.title());
            item.setCategory(block.category());
            item.setStartTime(block.start());
            item.setEndTime(block.end());
            item.setPlannedMinutes(block.plannedMinutes());
            item.setPriority(block.priority());
            item.setStatus("PLANNED");
            item.setSourceType(block.sourceType());
            item.setGeneratedBy("ENGINE");
            item.setLocked(false);
            item.setReason(block.reason());
            item.setSortOrder(order++);
            scheduleItemRepository.save(item);
        }

        return buildDailyResponse(userId, schedule, result.overflow());
    }

    @Transactional(readOnly = true)
    public SchedulingDtos.DailyScheduleResponse getDaily(UUID userId, LocalDate date) {
        return dailyScheduleRepository.findByUserIdAndScheduleDate(userId, date)
                .map(ds -> buildDailyResponse(userId, ds, List.of()))
                .orElseGet(() -> new SchedulingDtos.DailyScheduleResponse(
                        null, date, "BALANCED", null, 0, 0, 0, List.of(), List.of(), List.of()
                ));
    }

    @Transactional(readOnly = true)
    public List<SchedulingDtos.DailyScheduleResponse> getWeekly(UUID userId, LocalDate start) {
        LocalDate end = start.plusDays(6);
        Map<LocalDate, DailySchedule> byDate = dailyScheduleRepository
                .findByUserIdAndScheduleDateBetweenOrderByScheduleDateAsc(userId, start, end)
                .stream()
                .collect(Collectors.toMap(DailySchedule::getScheduleDate, ds -> ds));

        List<SchedulingDtos.DailyScheduleResponse> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            DailySchedule ds = byDate.get(d);
            if (ds != null) {
                days.add(buildDailyResponse(userId, ds, List.of()));
            } else {
                days.add(new SchedulingDtos.DailyScheduleResponse(
                        null, d, "BALANCED", null, 0, 0, 0, List.of(), List.of(), List.of()
                ));
            }
        }
        return days;
    }

    @Transactional(readOnly = true)
    public List<SchedulingDtos.DailyScheduleResponse> getMonthly(UUID userId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        return dailyScheduleRepository.findByUserIdAndScheduleDateBetweenOrderByScheduleDateAsc(userId, start, end)
                .stream()
                .map(ds -> buildDailyResponse(userId, ds, List.of()))
                .toList();
    }

    @Transactional
    public SchedulingDtos.ScheduleItemResponse addItem(
            UUID userId, UUID scheduleId, SchedulingDtos.ScheduleItemCreateRequest req
    ) {
        validateTimeRange(req.startTime(), req.endTime());
        DailySchedule schedule = dailyScheduleRepository.findById(scheduleId)
                .filter(ds -> ds.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found."));

        ScheduleItem item = new ScheduleItem();
        item.setUserId(userId);
        item.setDailyScheduleId(schedule.getId());
        item.setActivityId(req.activityId());
        item.setTopicId(req.topicId());
        item.setLifeAreaId(req.lifeAreaId());
        item.setTitle(req.title().trim());
        item.setCategory(req.category() != null ? req.category() : "MANUAL");
        item.setStartTime(req.startTime());
        item.setEndTime(req.endTime());
        item.setPlannedMinutes((int) ChronoUnit.MINUTES.between(req.startTime(), req.endTime()));
        item.setPriority(req.priority() != null ? req.priority() : "MEDIUM");
        item.setStatus("PLANNED");
        item.setSourceType("MANUAL");
        item.setGeneratedBy("USER");
        item.setLocked(req.locked() == null || req.locked());
        item.setNotes(req.notes());
        return toItemDto(scheduleItemRepository.save(item));
    }

    @Transactional
    public SchedulingDtos.ScheduleItemResponse ensureDailyAndAddItem(
            UUID userId, LocalDate date, SchedulingDtos.ScheduleItemCreateRequest req
    ) {
        DailySchedule schedule = dailyScheduleRepository.findByUserIdAndScheduleDate(userId, date)
                .orElseGet(() -> {
                    DailySchedule ds = new DailySchedule();
                    ds.setUserId(userId);
                    ds.setScheduleDate(date);
                    return dailyScheduleRepository.save(ds);
                });
        return addItem(userId, schedule.getId(), req);
    }

    @Transactional
    public SchedulingDtos.ScheduleItemResponse updateItem(
            UUID userId, UUID itemId, SchedulingDtos.ScheduleItemUpdateRequest req
    ) {
        ScheduleItem item = scheduleItemRepository.findByIdAndUserIdAndDeletedAtIsNull(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule item not found."));

        if (req.title() != null && !req.title().isBlank()) item.setTitle(req.title().trim());
        boolean movedTime = false;
        if (req.startTime() != null) {
            item.setStartTime(req.startTime());
            movedTime = true;
        }
        if (req.endTime() != null) {
            item.setEndTime(req.endTime());
            movedTime = true;
        }
        if (movedTime) {
            validateTimeRange(item.getStartTime(), item.getEndTime());
            item.setPlannedMinutes((int) ChronoUnit.MINUTES.between(item.getStartTime(), item.getEndTime()));
            // Moving an item manually locks it so future regeneration never overwrites user edits
            item.setLocked(true);
            item.setGeneratedBy("USER");
        }
        if (req.status() != null) item.setStatus(req.status());
        if (req.actualMinutes() != null) item.setActualMinutes(Math.max(0, req.actualMinutes()));
        if (req.locked() != null) item.setLocked(req.locked());
        if (req.notes() != null) item.setNotes(req.notes());
        return toItemDto(scheduleItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(UUID userId, UUID itemId) {
        ScheduleItem item = scheduleItemRepository.findByIdAndUserIdAndDeletedAtIsNull(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule item not found."));
        item.setDeletedAt(Instant.now());
        scheduleItemRepository.save(item);
    }

    @Transactional(readOnly = true)
    public List<SchedulingDtos.ConflictDto> detectConflicts(UUID userId, LocalDate date) {
        return dailyScheduleRepository.findByUserIdAndScheduleDate(userId, date)
                .map(ds -> SchedulingEngine.detectOverlaps(
                        scheduleItemRepository.findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(
                                ds.getId(), userId
                        )
                ))
                .orElse(List.of());
    }

    @Transactional(readOnly = true)
    public List<SchedulingDtos.RescheduleSuggestionDto> suggestReschedule(UUID userId, LocalDate fromDate) {
        DailySchedule current = dailyScheduleRepository.findByUserIdAndScheduleDate(userId, fromDate).orElse(null);
        if (current == null) return List.of();

        List<ScheduleItem> missed = scheduleItemRepository
                .findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(
                        current.getId(), userId
                ).stream()
                .filter(i -> !"FIXED".equals(i.getSourceType())
                        && ("PLANNED".equals(i.getStatus()) || "SKIPPED".equals(i.getStatus()) || "PARTIAL".equals(i.getStatus())))
                .toList();

        SchedulePreferences prefs = preferencesRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));

        List<SchedulingDtos.RescheduleSuggestionDto> suggestions = new ArrayList<>();
        LocalDate nextDay = fromDate.plusDays(1);
        List<SchedulingEngine.TimeInterval> busy = dailyScheduleRepository.findByUserIdAndScheduleDate(userId, nextDay)
                .map(ds -> scheduleItemRepository
                        .findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(
                                ds.getId(), userId
                        ).stream()
                        .map(i -> new SchedulingEngine.TimeInterval(i.getStartTime(), i.getEndTime()))
                        .toList())
                .orElse(List.of());
        List<SchedulingEngine.TimeInterval> free = new ArrayList<>(
                SchedulingEngine.computeFreeSlots(prefs.getWakeTime(), prefs.getBedTime(), busy)
        );

        for (ScheduleItem item : missed) {
            int duration = Math.max(15, item.getPlannedMinutes());
            for (int i = 0; i < free.size(); i++) {
                SchedulingEngine.TimeInterval slot = free.get(i);
                if (slot.minutes() >= duration) {
                    LocalTime start = slot.start();
                    LocalTime end = start.plusMinutes(duration);
                    suggestions.add(new SchedulingDtos.RescheduleSuggestionDto(
                            item.getId(), item.getTitle(), nextDay, start, end, duration,
                            "Moved to next available slot on " + nextDay
                    ));
                    LocalTime nextStart = end.plusMinutes(prefs.getBreakMinutes());
                    if (nextStart.isBefore(slot.end())) {
                        free.set(i, new SchedulingEngine.TimeInterval(nextStart, slot.end()));
                    } else {
                        free.remove(i);
                    }
                    break;
                }
            }
        }
        return suggestions;
    }

    @Transactional
    public List<SchedulingDtos.ScheduleItemResponse> applyReschedule(
            UUID userId, SchedulingDtos.ApplyRescheduleRequest request
    ) {
        List<SchedulingDtos.ScheduleItemResponse> created = new ArrayList<>();
        if (request == null || request.suggestions() == null) return created;
        for (SchedulingDtos.RescheduleSuggestionDto s : request.suggestions()) {
            created.add(ensureDailyAndAddItem(
                    userId,
                    s.suggestedDate(),
                    new SchedulingDtos.ScheduleItemCreateRequest(
                            s.title(), null, null, null, "RESCHEDULED",
                            s.suggestedStartTime(), s.suggestedEndTime(), "HIGH", true, s.reason()
                    )
            ));
        }
        return created;
    }

    private List<SchedulingEngine.Candidate> collectCandidates(
            UUID userId, LocalDate date, Set<UUID> skipActivityIds, Set<UUID> skipTopicIds
    ) {
        List<SchedulingEngine.Candidate> list = new ArrayList<>();

        for (Activity a : activityRepository
                .findByUserIdAndScheduledDateAndDeletedAtIsNullOrderByStartTimeAscCreatedAtAsc(userId, date)) {
            if ("COMPLETED".equals(a.getStatus()) || "SKIPPED".equals(a.getStatus())) continue;
            if (skipActivityIds.contains(a.getId())) continue;
            list.add(new SchedulingEngine.Candidate(
                    a.getId(), null, a.getLifeAreaId(), a.getName(),
                    a.getTrackingType(), "ACTIVITY", Math.max(15, a.getEstimatedMinutes()),
                    a.getPriority(), a.getScheduledDate(), false, false, true, true
            ));
        }

        List<Roadmap> activeRoadmaps = roadmapRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                .stream()
                .filter(r -> "ACTIVE".equals(r.getStatus()))
                .toList();

        for (Roadmap r : activeRoadmaps) {
            List<Topic> topics = topicRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(r.getId(), userId);
            Map<UUID, String> statusByTopic = topics.stream().collect(Collectors.toMap(Topic::getId, Topic::getStatus));
            List<RoadmapDependency> deps = dependencyRepository.findByRoadmapIdAndUserId(r.getId(), userId);

            int picked = 0;
            for (Topic t : topics) {
                if ("COMPLETED".equals(t.getStatus()) || skipTopicIds.contains(t.getId())) continue;
                boolean prereqsMet = deps.stream()
                        .filter(d -> "TOPIC".equals(d.getSourceType()) && t.getId().equals(d.getSourceId()))
                        .filter(d -> "TOPIC".equals(d.getDependsOnType()))
                        .allMatch(d -> "COMPLETED".equals(statusByTopic.get(d.getDependsOnId())));

                list.add(new SchedulingEngine.Candidate(
                        null, t.getId(), r.getLifeAreaId(), t.getName(),
                        "LEARNING", "ROADMAP_TOPIC", Math.max(15, t.getEstimatedMinutes()),
                        r.getPriority(), t.getDeadline() != null ? t.getDeadline() : r.getDeadline(),
                        false, t.isRevisionRequired(), false, prereqsMet
                ));
                if (prereqsMet && ++picked >= 2) break;
            }
        }
        return list;
    }

    private SchedulingDtos.DailyScheduleResponse buildDailyResponse(
            UUID userId, DailySchedule ds, List<SchedulingDtos.OverflowDto> overflow
    ) {
        List<ScheduleItem> items = scheduleItemRepository
                .findByDailyScheduleIdAndUserIdAndDeletedAtIsNullOrderByStartTimeAscSortOrderAsc(ds.getId(), userId);
        int planned = items.stream().mapToInt(ScheduleItem::getPlannedMinutes).sum();
        int actual = items.stream().mapToInt(ScheduleItem::getActualMinutes).sum();
        long completed = items.stream().filter(i -> "COMPLETED".equals(i.getStatus())).count();
        int pct = items.isEmpty() ? 0 : (int) Math.round((completed * 100.0) / items.size());

        return new SchedulingDtos.DailyScheduleResponse(
                ds.getId(),
                ds.getScheduleDate(),
                ds.getStrategy(),
                ds.getGeneratedAt(),
                planned,
                actual,
                pct,
                items.stream().map(this::toItemDto).toList(),
                SchedulingEngine.detectOverlaps(items),
                overflow
        );
    }

    private void applyFixed(FixedCommitment fc, SchedulingDtos.FixedCommitmentRequest req) {
        fc.setTitle(req.title().trim());
        fc.setCategory(req.category() != null && !req.category().isBlank() ? req.category().trim() : "FIXED");
        fc.setLifeAreaId(req.lifeAreaId());
        fc.setDaysOfWeek(req.daysOfWeek().toUpperCase());
        fc.setStartTime(req.startTime());
        fc.setEndTime(req.endTime());
        if (req.active() != null) fc.setActive(req.active());
    }

    private void validateTimeRange(LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE",
                    "End time must be after start time.");
        }
    }

    private SchedulePreferences defaultPreferences(UUID userId) {
        SchedulePreferences p = new SchedulePreferences();
        p.setUserId(userId);
        return p;
    }

    private SchedulingDtos.SchedulePreferencesDto toPrefsDto(SchedulePreferences p) {
        return new SchedulingDtos.SchedulePreferencesDto(
                p.getWakeTime(), p.getBedTime(), p.getMaxSessionMinutes(), p.getBreakMinutes(),
                p.getDefaultStrategy(), p.getWeeklyHolidays(),
                p.getStudyWindowStart(), p.getStudyWindowEnd(),
                p.getWorkoutWindowStart(), p.getWorkoutWindowEnd(),
                p.getWeightPriority(), p.getWeightDeadline(), p.getWeightMissed(),
                p.getWeightRevision(), p.getWeightBalance()
        );
    }

    private SchedulingDtos.FixedCommitmentResponse toFixedDto(FixedCommitment fc) {
        return new SchedulingDtos.FixedCommitmentResponse(
                fc.getId(), fc.getLifeAreaId(), fc.getTitle(), fc.getCategory(),
                fc.getDaysOfWeek(), fc.getStartTime(), fc.getEndTime(), fc.isActive()
        );
    }

    private SchedulingDtos.ScheduleItemResponse toItemDto(ScheduleItem i) {
        return new SchedulingDtos.ScheduleItemResponse(
                i.getId(), i.getDailyScheduleId(), i.getActivityId(), i.getTopicId(),
                i.getLifeAreaId(), i.getTitle(), i.getCategory(), i.getStartTime(), i.getEndTime(),
                i.getPlannedMinutes(), i.getActualMinutes(), i.getPriority(), i.getStatus(),
                i.getSourceType(), i.getGeneratedBy(), i.isLocked(), i.getReason(), i.getNotes(),
                i.getSortOrder()
        );
    }
}

