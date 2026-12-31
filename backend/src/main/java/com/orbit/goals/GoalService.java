package com.orbit.goals;

import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.lifeareas.LifeAreaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalMilestoneRepository milestoneRepository;
    private final LifeAreaService lifeAreaService;

    public GoalService(
            GoalRepository goalRepository,
            GoalMilestoneRepository milestoneRepository,
            LifeAreaService lifeAreaService
    ) {
        this.goalRepository = goalRepository;
        this.milestoneRepository = milestoneRepository;
        this.lifeAreaService = lifeAreaService;
    }

    @Transactional(readOnly = true)
    public List<GoalDtos.GoalResponse> list(UUID userId, String horizon, String status, LocalDate today) {
        List<Goal> goals;
        if (horizon != null && !horizon.isBlank()) {
            goals = goalRepository.findByUserIdAndHorizonAndDeletedAtIsNullOrderByTargetDateAsc(userId, horizon);
        } else if (status != null && !status.isBlank()) {
            goals = goalRepository.findByUserIdAndStatusAndDeletedAtIsNullOrderByTargetDateAsc(userId, status);
        } else {
            goals = goalRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId);
        }
        return goals.stream().map(g -> toResponse(userId, g, today)).toList();
    }

    @Transactional(readOnly = true)
    public GoalDtos.GoalResponse get(UUID userId, UUID id, LocalDate today) {
        return toResponse(userId, findOwned(userId, id), today);
    }

    @Transactional
    public GoalDtos.GoalResponse create(UUID userId, GoalDtos.GoalRequest request, LocalDate today) {
        Goal goal = new Goal();
        goal.setUserId(userId);
        applyRequest(userId, goal, request);
        if (goal.getStartDate() == null) {
            goal.setStartDate(today);
        }
        return toResponse(userId, goalRepository.save(goal), today);
    }

    @Transactional
    public GoalDtos.GoalResponse update(UUID userId, UUID id, GoalDtos.GoalRequest request, LocalDate today) {
        Goal goal = findOwned(userId, id);
        applyRequest(userId, goal, request);
        return toResponse(userId, goalRepository.save(goal), today);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Goal goal = findOwned(userId, id);
        goal.setDeletedAt(Instant.now());
        goalRepository.save(goal);
    }

    @Transactional
    public GoalDtos.MilestoneResponse addMilestone(UUID userId, UUID goalId, GoalDtos.MilestoneRequest request) {
        Goal goal = findOwned(userId, goalId);
        GoalMilestone m = new GoalMilestone();
        m.setUserId(userId);
        m.setGoalId(goalId);
        applyMilestone(m, request);
        m = milestoneRepository.save(m);
        recalculateProgressFromMilestones(userId, goal);
        return toMilestoneResponse(m);
    }

    @Transactional
    public GoalDtos.MilestoneResponse updateMilestone(
            UUID userId, UUID goalId, UUID milestoneId, GoalDtos.MilestoneRequest request
    ) {
        Goal goal = findOwned(userId, goalId);
        GoalMilestone m = milestoneRepository.findByIdAndGoalIdAndUserId(milestoneId, goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found."));
        applyMilestone(m, request);
        m = milestoneRepository.save(m);
        recalculateProgressFromMilestones(userId, goal);
        return toMilestoneResponse(m);
    }

    @Transactional
    public void deleteMilestone(UUID userId, UUID goalId, UUID milestoneId) {
        Goal goal = findOwned(userId, goalId);
        GoalMilestone m = milestoneRepository.findByIdAndGoalIdAndUserId(milestoneId, goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found."));
        milestoneRepository.delete(m);
        recalculateProgressFromMilestones(userId, goal);
    }

    @Transactional(readOnly = true)
    public GoalDtos.GoalPredictionResponse getPrediction(UUID userId, UUID goalId, LocalDate today) {
        return GoalPredictor.predict(findOwned(userId, goalId), today);
    }

    public Goal findOwned(UUID userId, UUID id) {
        return goalRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found."));
    }

    private void applyRequest(UUID userId, Goal goal, GoalDtos.GoalRequest request) {
        goal.setTitle(request.title().trim());
        goal.setDescription(request.description() != null ? request.description().trim() : null);
        if (request.lifeAreaId() != null) {
            lifeAreaService.findOwned(userId, request.lifeAreaId());
            goal.setLifeAreaId(request.lifeAreaId());
        } else {
            goal.setLifeAreaId(null);
        }
        if (request.horizon() != null) goal.setHorizon(request.horizon());
        if (request.priority() != null) goal.setPriority(request.priority());
        if (request.status() != null) goal.setStatus(request.status());
        goal.setStartDate(request.startDate());
        goal.setTargetDate(request.targetDate());
        goal.setTargetValue(request.targetValue());
        if (request.currentValue() != null) goal.setCurrentValue(request.currentValue());
        goal.setTargetUnit(request.targetUnit() != null ? request.targetUnit().trim() : null);

        if (request.progressPercent() != null) {
            goal.setProgressPercent(request.progressPercent());
        } else if (goal.getTargetValue() != null && goal.getTargetValue() > 0) {
            int computed = (int) Math.min(100, Math.round((goal.getCurrentValue() / goal.getTargetValue()) * 100.0));
            goal.setProgressPercent(computed);
        }
    }

    private void applyMilestone(GoalMilestone m, GoalDtos.MilestoneRequest request) {
        m.setTitle(request.title().trim());
        m.setDescription(request.description() != null ? request.description().trim() : null);
        m.setDueDate(request.dueDate());
        if (request.sortOrder() != null) m.setSortOrder(request.sortOrder());
        if (request.completed() != null) {
            boolean wasCompleted = m.isCompleted();
            m.setCompleted(request.completed());
            if (request.completed() && !wasCompleted) {
                m.setCompletedAt(Instant.now());
            } else if (!request.completed()) {
                m.setCompletedAt(null);
            }
        }
    }

    private void recalculateProgressFromMilestones(UUID userId, Goal goal) {
        List<GoalMilestone> milestones = milestoneRepository.findByGoalIdAndUserIdOrderBySortOrderAscCreatedAtAsc(
                goal.getId(), userId
        );
        if (!milestones.isEmpty() && (goal.getTargetValue() == null || goal.getTargetValue() <= 0)) {
            long done = milestones.stream().filter(GoalMilestone::isCompleted).count();
            int pct = (int) Math.round((done * 100.0) / milestones.size());
            goal.setProgressPercent(pct);
            goalRepository.save(goal);
        }
    }

    private GoalDtos.GoalResponse toResponse(UUID userId, Goal g, LocalDate today) {
        List<GoalDtos.MilestoneResponse> milestones = milestoneRepository
                .findByGoalIdAndUserIdOrderBySortOrderAscCreatedAtAsc(g.getId(), userId)
                .stream()
                .map(this::toMilestoneResponse)
                .toList();

        return new GoalDtos.GoalResponse(
                g.getId(),
                g.getLifeAreaId(),
                g.getTitle(),
                g.getDescription(),
                g.getHorizon(),
                g.getPriority(),
                g.getStatus(),
                g.getStartDate(),
                g.getTargetDate(),
                g.getTargetValue(),
                g.getCurrentValue(),
                g.getTargetUnit(),
                g.getProgressPercent(),
                milestones,
                GoalPredictor.predict(g, today),
                g.getCreatedAt(),
                g.getUpdatedAt()
        );
    }

    private GoalDtos.MilestoneResponse toMilestoneResponse(GoalMilestone m) {
        return new GoalDtos.MilestoneResponse(
                m.getId(),
                m.getGoalId(),
                m.getTitle(),
                m.getDescription(),
                m.getDueDate(),
                m.isCompleted(),
                m.getCompletedAt(),
                m.getSortOrder()
        );
    }
}

