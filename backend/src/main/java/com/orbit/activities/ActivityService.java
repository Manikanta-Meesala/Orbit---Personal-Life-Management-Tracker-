package com.orbit.activities;

import com.orbit.common.dto.PageResponse;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.goals.GoalService;
import com.orbit.lifeareas.LifeAreaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivityCategoryRepository categoryRepository;
    private final RecurringRuleRepository recurringRuleRepository;
    private final LifeAreaService lifeAreaService;
    private final GoalService goalService;

    public ActivityService(
            ActivityRepository activityRepository,
            ActivityCategoryRepository categoryRepository,
            RecurringRuleRepository recurringRuleRepository,
            LifeAreaService lifeAreaService,
            GoalService goalService
    ) {
        this.activityRepository = activityRepository;
        this.categoryRepository = categoryRepository;
        this.recurringRuleRepository = recurringRuleRepository;
        this.lifeAreaService = lifeAreaService;
        this.goalService = goalService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityDtos.ActivityResponse> search(
            UUID userId, LocalDate date, String status, UUID lifeAreaId, UUID goalId, int page, int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Activity> result = activityRepository.search(
                userId,
                date,
                (status != null && !status.isBlank()) ? status : null,
                lifeAreaId,
                goalId,
                PageRequest.of(Math.max(page, 0), safeSize)
        );
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<ActivityDtos.ActivityResponse> listForDate(UUID userId, LocalDate date) {
        return activityRepository.findByUserIdAndScheduledDateAndDeletedAtIsNullOrderByStartTimeAscCreatedAtAsc(userId, date)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityDtos.ActivityResponse get(UUID userId, UUID id) {
        return toResponse(findOwned(userId, id));
    }

    @Transactional
    public ActivityDtos.ActivityResponse create(UUID userId, ActivityDtos.ActivityRequest request) {
        Activity a = new Activity();
        a.setUserId(userId);
        applyRequest(userId, a, request);
        return toResponse(activityRepository.save(a));
    }

    @Transactional
    public ActivityDtos.ActivityResponse update(UUID userId, UUID id, ActivityDtos.ActivityRequest request) {
        Activity a = findOwned(userId, id);
        applyRequest(userId, a, request);
        return toResponse(activityRepository.save(a));
    }

    @Transactional
    public ActivityDtos.ActivityResponse updateStatus(UUID userId, UUID id, ActivityDtos.ActivityStatusRequest request) {
        Activity a = findOwned(userId, id);
        setStatusExplicitly(a, request.status());
        if (request.actualMinutes() != null) {
            a.setActualMinutes(request.actualMinutes());
        }
        if (request.achievedValue() != null) {
            a.setAchievedValue(request.achievedValue());
        }
        if (request.notes() != null) {
            a.setNotes(request.notes().trim());
        }
        return toResponse(activityRepository.save(a));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Activity a = findOwned(userId, id);
        a.setDeletedAt(Instant.now());
        activityRepository.save(a);
    }

    // Categories
    @Transactional(readOnly = true)
    public List<ActivityDtos.ActivityCategoryResponse> listCategories(UUID userId) {
        return categoryRepository.findByUserIdOrderByNameAsc(userId).stream()
                .map(c -> new ActivityDtos.ActivityCategoryResponse(c.getId(), c.getName(), c.getColor(), c.getIcon()))
                .toList();
    }

    @Transactional
    public ActivityDtos.ActivityCategoryResponse createCategory(UUID userId, ActivityDtos.ActivityCategoryRequest request) {
        ActivityCategory c = new ActivityCategory();
        c.setUserId(userId);
        c.setName(request.name().trim());
        if (request.color() != null && !request.color().isBlank()) c.setColor(request.color().trim());
        if (request.icon() != null && !request.icon().isBlank()) c.setIcon(request.icon().trim());
        c = categoryRepository.save(c);
        return new ActivityDtos.ActivityCategoryResponse(c.getId(), c.getName(), c.getColor(), c.getIcon());
    }

    // Recurring rules
    @Transactional(readOnly = true)
    public List<ActivityDtos.RecurringRuleResponse> listRecurringRules(UUID userId) {
        return recurringRuleRepository.findByUserIdAndActiveTrueOrderByStartDateAsc(userId).stream()
                .map(this::toRuleResponse)
                .toList();
    }

    @Transactional
    public ActivityDtos.RecurringRuleResponse createRecurringRule(UUID userId, ActivityDtos.RecurringRuleRequest request) {
        RecurringRule r = new RecurringRule();
        r.setUserId(userId);
        applyRule(r, request);
        return toRuleResponse(recurringRuleRepository.save(r));
    }

    @Transactional
    public ActivityDtos.RecurringRuleResponse updateRecurringRule(
            UUID userId, UUID id, ActivityDtos.RecurringRuleRequest request
    ) {
        RecurringRule r = recurringRuleRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring rule not found."));
        applyRule(r, request);
        return toRuleResponse(recurringRuleRepository.save(r));
    }

    @Transactional
    public void deleteRecurringRule(UUID userId, UUID id) {
        RecurringRule r = recurringRuleRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring rule not found."));
        recurringRuleRepository.delete(r);
    }

    public Activity findOwned(UUID userId, UUID id) {
        return activityRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found."));
    }

    private void applyRequest(UUID userId, Activity a, ActivityDtos.ActivityRequest request) {
        a.setName(request.name().trim());
        a.setDescription(request.description() != null ? request.description().trim() : null);

        if (request.lifeAreaId() != null) {
            lifeAreaService.findOwned(userId, request.lifeAreaId());
            a.setLifeAreaId(request.lifeAreaId());
        } else {
            a.setLifeAreaId(null);
        }

        if (request.categoryId() != null) {
            categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Activity category not found."));
            a.setCategoryId(request.categoryId());
        } else {
            a.setCategoryId(null);
        }

        if (request.goalId() != null) {
            goalService.findOwned(userId, request.goalId());
            a.setGoalId(request.goalId());
        } else {
            a.setGoalId(null);
        }

        if (request.recurringRuleId() != null) {
            recurringRuleRepository.findByIdAndUserId(request.recurringRuleId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Recurring rule not found."));
            a.setRecurringRuleId(request.recurringRuleId());
        } else {
            a.setRecurringRuleId(null);
        }

        a.setScheduledDate(request.scheduledDate());
        a.setStartTime(request.startTime());
        a.setEndTime(request.endTime());
        if (request.estimatedMinutes() != null) a.setEstimatedMinutes(request.estimatedMinutes());
        if (request.actualMinutes() != null) a.setActualMinutes(request.actualMinutes());
        if (request.priority() != null) a.setPriority(request.priority());
        if (request.trackingType() != null) a.setTrackingType(request.trackingType());
        a.setTargetValue(request.targetValue());
        a.setAchievedValue(request.achievedValue());
        a.setTargetUnit(request.targetUnit() != null ? request.targetUnit().trim() : null);
        a.setCustomConfigJson(request.customConfigJson());
        if (request.status() != null) setStatusExplicitly(a, request.status());
        a.setNotes(request.notes() != null ? request.notes().trim() : null);
    }

    private void setStatusExplicitly(Activity a, String nextStatus) {
        String prev = a.getStatus();
        a.setStatus(nextStatus);
        if ("COMPLETED".equals(nextStatus) && !"COMPLETED".equals(prev)) {
            a.setCompletedAt(Instant.now());
        } else if (!"COMPLETED".equals(nextStatus)) {
            a.setCompletedAt(null);
        }
    }

    private void applyRule(RecurringRule r, ActivityDtos.RecurringRuleRequest req) {
        r.setFrequency(req.frequency());
        r.setIntervalValue(req.intervalValue() != null ? req.intervalValue() : 1);
        r.setDaysOfWeek(req.daysOfWeek());
        r.setStartDate(req.startDate());
        r.setEndDate(req.endDate());
        if (req.active() != null) r.setActive(req.active());
    }

    private ActivityDtos.RecurringRuleResponse toRuleResponse(RecurringRule r) {
        return new ActivityDtos.RecurringRuleResponse(
                r.getId(), r.getFrequency(), r.getIntervalValue(), r.getDaysOfWeek(),
                r.getStartDate(), r.getEndDate(), r.isActive()
        );
    }

    private ActivityDtos.ActivityResponse toResponse(Activity a) {
        return new ActivityDtos.ActivityResponse(
                a.getId(), a.getLifeAreaId(), a.getCategoryId(), a.getGoalId(), a.getRecurringRuleId(),
                a.getName(), a.getDescription(), a.getScheduledDate(), a.getStartTime(), a.getEndTime(),
                a.getEstimatedMinutes(), a.getActualMinutes(), a.getPriority(), a.getTrackingType(),
                a.getTargetValue(), a.getAchievedValue(), a.getTargetUnit(), a.getCustomConfigJson(),
                a.getStatus(), a.getCompletedAt(), a.getNotes(), a.getCreatedAt(), a.getUpdatedAt()
        );
    }
}

