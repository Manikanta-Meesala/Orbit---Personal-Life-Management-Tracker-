package com.orbit.habits;

import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.lifeareas.LifeAreaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class HabitService {

    private final HabitRepository habitRepository;
    private final HabitLogRepository habitLogRepository;
    private final LifeAreaService lifeAreaService;

    public HabitService(
            HabitRepository habitRepository,
            HabitLogRepository habitLogRepository,
            LifeAreaService lifeAreaService
    ) {
        this.habitRepository = habitRepository;
        this.habitLogRepository = habitLogRepository;
        this.lifeAreaService = lifeAreaService;
    }

    @Transactional(readOnly = true)
    public List<HabitDtos.HabitResponse> list(UUID userId, boolean includeArchived, LocalDate today) {
        List<Habit> habits = includeArchived
                ? habitRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtAsc(userId)
                : habitRepository.findByUserIdAndArchivedFalseAndDeletedAtIsNullOrderByCreatedAtAsc(userId);
        return habits.stream().map(h -> toResponse(userId, h, today)).toList();
    }

    @Transactional(readOnly = true)
    public HabitDtos.HabitResponse get(UUID userId, UUID id, LocalDate today) {
        return toResponse(userId, findOwned(userId, id), today);
    }

    @Transactional
    public HabitDtos.HabitResponse create(UUID userId, HabitDtos.HabitRequest request, LocalDate today) {
        Habit h = new Habit();
        h.setUserId(userId);
        applyRequest(userId, h, request, today);
        return toResponse(userId, habitRepository.save(h), today);
    }

    @Transactional
    public HabitDtos.HabitResponse update(UUID userId, UUID id, HabitDtos.HabitRequest request, LocalDate today) {
        Habit h = findOwned(userId, id);
        applyRequest(userId, h, request, today);
        return toResponse(userId, habitRepository.save(h), today);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Habit h = findOwned(userId, id);
        h.setDeletedAt(Instant.now());
        habitRepository.save(h);
    }

    @Transactional
    public HabitDtos.HabitLogResponse log(UUID userId, UUID habitId, HabitDtos.HabitLogRequest request) {
        Habit habit = findOwned(userId, habitId);
        HabitLog log = habitLogRepository.findByHabitIdAndUserIdAndLogDate(habitId, userId, request.logDate())
                .orElseGet(() -> {
                    HabitLog created = new HabitLog();
                    created.setUserId(userId);
                    created.setHabitId(habitId);
                    created.setLogDate(request.logDate());
                    return created;
                });

        log.setStatus(request.status());
        if (request.value() != null) {
            log.setValue(request.value());
        } else if ("COMPLETED".equals(request.status())) {
            log.setValue(habit.getTargetValue());
        } else {
            log.setValue(0.0);
        }
        log.setNotes(request.notes() != null ? request.notes().trim() : null);
        return toLogResponse(habitLogRepository.save(log));
    }

    @Transactional(readOnly = true)
    public List<HabitDtos.HabitLogResponse> getHistory(UUID userId, UUID habitId) {
        findOwned(userId, habitId);
        return habitLogRepository.findByHabitIdAndUserIdOrderByLogDateDesc(habitId, userId)
                .stream()
                .map(this::toLogResponse)
                .toList();
    }

    public Habit findOwned(UUID userId, UUID id) {
        return habitRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Habit not found."));
    }

    private void applyRequest(UUID userId, Habit h, HabitDtos.HabitRequest req, LocalDate today) {
        h.setName(req.name().trim());
        h.setDescription(req.description() != null ? req.description().trim() : null);
        if (req.lifeAreaId() != null) {
            lifeAreaService.findOwned(userId, req.lifeAreaId());
            h.setLifeAreaId(req.lifeAreaId());
        } else {
            h.setLifeAreaId(null);
        }
        if (req.habitType() != null) h.setHabitType(req.habitType());
        if (req.frequency() != null) h.setFrequency(req.frequency());
        if (req.targetValue() != null) h.setTargetValue(req.targetValue());
        h.setTargetUnit(req.targetUnit() != null ? req.targetUnit().trim() : null);
        if (req.weeklyTarget() != null) h.setWeeklyTarget(req.weeklyTarget());
        h.setScheduledDays(req.scheduledDays());
        h.setRestDays(req.restDays());
        h.setReminderTime(req.reminderTime());
        if (req.startDate() != null) {
            h.setStartDate(req.startDate());
        } else if (h.getStartDate() == null) {
            h.setStartDate(today);
        }
        if (req.archived() != null) h.setArchived(req.archived());
    }

    private HabitDtos.HabitResponse toResponse(UUID userId, Habit h, LocalDate today) {
        List<HabitLog> allLogs = habitLogRepository.findByHabitIdAndUserIdOrderByLogDateDesc(h.getId(), userId);
        HabitStreakCalculator.StreakStats stats = HabitStreakCalculator.calculate(h, allLogs, today);

        HabitDtos.HabitLogResponse todayLog = allLogs.stream()
                .filter(l -> today.equals(l.getLogDate()))
                .findFirst()
                .map(this::toLogResponse)
                .orElse(null);

        LocalDate sevenDaysAgo = today.minusDays(6);
        List<HabitDtos.HabitLogResponse> recent7 = allLogs.stream()
                .filter(l -> !l.getLogDate().isBefore(sevenDaysAgo) && !l.getLogDate().isAfter(today))
                .map(this::toLogResponse)
                .toList();

        return new HabitDtos.HabitResponse(
                h.getId(), h.getLifeAreaId(), h.getName(), h.getDescription(),
                h.getHabitType(), h.getFrequency(), h.getTargetValue(), h.getTargetUnit(),
                h.getWeeklyTarget(), h.getScheduledDays(), h.getRestDays(), h.getReminderTime(),
                h.getStartDate(), h.isArchived(),
                stats.currentStreak(), stats.longestStreak(), stats.consistency30DayPct(),
                todayLog, recent7, h.getCreatedAt(), h.getUpdatedAt()
        );
    }

    private HabitDtos.HabitLogResponse toLogResponse(HabitLog log) {
        return new HabitDtos.HabitLogResponse(
                log.getId(), log.getHabitId(), log.getLogDate(), log.getStatus(), log.getValue(), log.getNotes()
        );
    }
}

