package com.orbit.lifeareas;

import com.orbit.activities.Activity;
import com.orbit.activities.ActivityRepository;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.goals.GoalRepository;
import com.orbit.habits.HabitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class LifeAreaService {

    private record DefaultAreaSeed(String name, String description, String icon, String color, int priority) {}

    public static final List<DefaultAreaSeed> DEFAULT_AREAS = List.of(
            new DefaultAreaSeed("Learning & Education", "Structured study, courses, exams, and core subjects.", "book-open", "#4F46E5", 5),
            new DefaultAreaSeed("Career & Professional Development", "Skills, projects, interviews, and career growth.", "briefcase", "#2563EB", 5),
            new DefaultAreaSeed("Fitness & Bodybuilding", "Strength training, workouts, splits, and physical progress.", "dumbbell", "#059669", 4),
            new DefaultAreaSeed("Health & Recovery", "Sleep, nutrition, hydration, mobility, and recovery.", "heart-pulse", "#0D9488", 4),
            new DefaultAreaSeed("Meditation & Mental Wellness", "Mindfulness, breathing, journaling, and mental clarity.", "sparkles", "#7C3AED", 4),
            new DefaultAreaSeed("Spiritual Activities", "Optional personal reflection, prayer, or spiritual routines.", "sun", "#D97706", 3),
            new DefaultAreaSeed("English & Communication", "Speaking, vocabulary, listening, reading, and writing.", "message-circle", "#0284C7", 4),
            new DefaultAreaSeed("Reading & Knowledge", "Books, articles, notes, and lifelong reading.", "library", "#E11D48", 3),
            new DefaultAreaSeed("Personal Responsibilities", "Errands, finances, family, and life administration.", "home", "#475569", 3),
            new DefaultAreaSeed("Daily Routines", "Morning, evening, and recurring everyday habits.", "repeat", "#0891B2", 4)
    );

    private final LifeAreaRepository lifeAreaRepository;
    private final GoalRepository goalRepository;
    private final ActivityRepository activityRepository;
    private final HabitRepository habitRepository;

    public LifeAreaService(
            LifeAreaRepository lifeAreaRepository,
            GoalRepository goalRepository,
            ActivityRepository activityRepository,
            HabitRepository habitRepository
    ) {
        this.lifeAreaRepository = lifeAreaRepository;
        this.goalRepository = goalRepository;
        this.activityRepository = activityRepository;
        this.habitRepository = habitRepository;
    }

    @Transactional
    public void seedDefaultsForUser(UUID userId) {
        if (lifeAreaRepository.existsByUserIdAndDeletedAtIsNull(userId)) {
            return;
        }
        int order = 0;
        for (DefaultAreaSeed seed : DEFAULT_AREAS) {
            LifeArea area = new LifeArea();
            area.setUserId(userId);
            area.setName(seed.name());
            area.setDescription(seed.description());
            area.setIcon(seed.icon());
            area.setColor(seed.color());
            area.setPriority(seed.priority());
            area.setSortOrder(order++);
            area.setDefault(true);
            lifeAreaRepository.save(area);
        }
    }

    @Transactional(readOnly = true)
    public List<LifeAreaDtos.LifeAreaResponse> list(UUID userId) {
        return lifeAreaRepository.findByUserIdAndDeletedAtIsNullOrderBySortOrderAscNameAsc(userId)
                .stream()
                .map(area -> toResponse(userId, area))
                .toList();
    }

    @Transactional(readOnly = true)
    public LifeAreaDtos.LifeAreaResponse get(UUID userId, UUID id) {
        return toResponse(userId, findOwned(userId, id));
    }

    @Transactional
    public LifeAreaDtos.LifeAreaResponse create(UUID userId, LifeAreaDtos.LifeAreaRequest request) {
        LifeArea area = new LifeArea();
        area.setUserId(userId);
        applyRequest(area, request);
        if (request.sortOrder() == null) {
            area.setSortOrder((int) lifeAreaRepository.countByUserIdAndDeletedAtIsNull(userId));
        }
        area.setDefault(false);
        return toResponse(userId, lifeAreaRepository.save(area));
    }

    @Transactional
    public LifeAreaDtos.LifeAreaResponse update(UUID userId, UUID id, LifeAreaDtos.LifeAreaRequest request) {
        LifeArea area = findOwned(userId, id);
        applyRequest(area, request);
        return toResponse(userId, lifeAreaRepository.save(area));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        LifeArea area = findOwned(userId, id);
        area.setDeletedAt(Instant.now());
        lifeAreaRepository.save(area);
    }

    @Transactional(readOnly = true)
    public LifeAreaDtos.LifeAreaAnalyticsResponse getAnalytics(UUID userId, UUID id) {
        LifeArea area = findOwned(userId, id);
        long totalGoals = goalRepository.countByUserIdAndLifeAreaIdAndDeletedAtIsNull(userId, id);
        long completedGoals = goalRepository.countByUserIdAndLifeAreaIdAndStatusAndDeletedAtIsNull(userId, id, "COMPLETED");
        List<Activity> activities = activityRepository.findByUserIdAndLifeAreaIdAndDeletedAtIsNull(userId, id);
        long completedActivities = activities.stream().filter(a -> "COMPLETED".equals(a.getStatus())).count();
        int estMinutes = activities.stream().mapToInt(Activity::getEstimatedMinutes).sum();
        int actMinutes = activities.stream().mapToInt(Activity::getActualMinutes).sum();
        long activeHabits = habitRepository.countByUserIdAndLifeAreaIdAndArchivedFalseAndDeletedAtIsNull(userId, id);

        return new LifeAreaDtos.LifeAreaAnalyticsResponse(
                area.getId(),
                area.getName(),
                totalGoals,
                completedGoals,
                activities.size(),
                completedActivities,
                estMinutes,
                actMinutes,
                activeHabits
        );
    }

    public LifeArea findOwned(UUID userId, UUID id) {
        return lifeAreaRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Life area not found."));
    }

    private void applyRequest(LifeArea area, LifeAreaDtos.LifeAreaRequest request) {
        area.setName(request.name().trim());
        area.setDescription(request.description() != null ? request.description().trim() : null);
        if (request.icon() != null && !request.icon().isBlank()) {
            area.setIcon(request.icon().trim());
        }
        if (request.color() != null && !request.color().isBlank()) {
            area.setColor(request.color().trim());
        }
        if (request.priority() != null) {
            area.setPriority(request.priority());
        }
        if (request.sortOrder() != null) {
            area.setSortOrder(request.sortOrder());
        }
        if (request.archived() != null) {
            area.setArchived(request.archived());
        }
    }

    private LifeAreaDtos.LifeAreaResponse toResponse(UUID userId, LifeArea area) {
        UUID areaId = area.getId();
        return new LifeAreaDtos.LifeAreaResponse(
                areaId,
                area.getName(),
                area.getDescription(),
                area.getIcon(),
                area.getColor(),
                area.getPriority(),
                area.getSortOrder(),
                area.isDefault(),
                area.isArchived(),
                goalRepository.countByUserIdAndLifeAreaIdAndDeletedAtIsNull(userId, areaId),
                activityRepository.countByUserIdAndLifeAreaIdAndDeletedAtIsNull(userId, areaId),
                activityRepository.countByUserIdAndLifeAreaIdAndStatusAndDeletedAtIsNull(userId, areaId, "COMPLETED"),
                habitRepository.countByUserIdAndLifeAreaIdAndArchivedFalseAndDeletedAtIsNull(userId, areaId),
                area.getCreatedAt(),
                area.getUpdatedAt()
        );
    }
}

