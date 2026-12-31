package com.orbit.roadmaps;

import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.goals.GoalService;
import com.orbit.lifeareas.LifeAreaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RoadmapService {

    private final RoadmapRepository roadmapRepository;
    private final RoadmapPhaseRepository phaseRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final SubtopicRepository subtopicRepository;
    private final LearningTaskRepository taskRepository;
    private final RoadmapDependencyRepository dependencyRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final LifeAreaService lifeAreaService;
    private final GoalService goalService;

    public RoadmapService(
            RoadmapRepository roadmapRepository,
            RoadmapPhaseRepository phaseRepository,
            SubjectRepository subjectRepository,
            TopicRepository topicRepository,
            SubtopicRepository subtopicRepository,
            LearningTaskRepository taskRepository,
            RoadmapDependencyRepository dependencyRepository,
            TopicProgressRepository topicProgressRepository,
            LifeAreaService lifeAreaService,
            GoalService goalService
    ) {
        this.roadmapRepository = roadmapRepository;
        this.phaseRepository = phaseRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.subtopicRepository = subtopicRepository;
        this.taskRepository = taskRepository;
        this.dependencyRepository = dependencyRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.lifeAreaService = lifeAreaService;
        this.goalService = goalService;
    }

    @Transactional(readOnly = true)
    public List<RoadmapDtos.RoadmapSummaryResponse> list(UUID userId) {
        return roadmapRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                .stream()
                .map(r -> toSummary(userId, r))
                .toList();
    }

    @Transactional(readOnly = true)
    public RoadmapDtos.RoadmapTreeResponse getTree(UUID userId, UUID roadmapId) {
        Roadmap roadmap = findOwned(userId, roadmapId);
        List<RoadmapPhase> phases = phaseRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        List<Subject> subjects = subjectRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        List<Topic> topics = topicRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        List<Subtopic> subtopics = subtopicRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        List<LearningTask> tasks = taskRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        List<RoadmapDependency> deps = dependencyRepository.findByRoadmapIdAndUserId(roadmapId, userId);

        Map<UUID, List<Subtopic>> subByTopic = subtopics.stream().collect(Collectors.groupingBy(Subtopic::getTopicId));
        Map<UUID, List<LearningTask>> taskByTopic = tasks.stream().collect(Collectors.groupingBy(LearningTask::getTopicId));
        Map<UUID, List<Topic>> topicBySubject = topics.stream().collect(Collectors.groupingBy(Topic::getSubjectId));
        Map<UUID, List<Subject>> subjectByPhase = subjects.stream().collect(Collectors.groupingBy(Subject::getPhaseId));

        List<RoadmapDtos.PhaseNode> phaseNodes = phases.stream()
                .map(p -> new RoadmapDtos.PhaseNode(
                        p.getId(), p.getRoadmapId(), p.getName(), p.getDescription(),
                        p.getEstimatedMinutes(), p.getDeadline(), p.getSortOrder(),
                        subjectByPhase.getOrDefault(p.getId(), List.of()).stream()
                                .map(s -> new RoadmapDtos.SubjectNode(
                                        s.getId(), s.getPhaseId(), s.getName(), s.getDescription(),
                                        s.getEstimatedMinutes(), s.getDeadline(), s.getSortOrder(),
                                        topicBySubject.getOrDefault(s.getId(), List.of()).stream()
                                                .map(t -> new RoadmapDtos.TopicNode(
                                                        t.getId(), t.getSubjectId(), t.getName(), t.getDescription(),
                                                        t.getEstimatedMinutes(), t.getActualMinutes(),
                                                        t.isPracticeRequired(), t.isRevisionRequired(),
                                                        t.getDeadline(), t.getStatus(), t.getSortOrder(),
                                                        subByTopic.getOrDefault(t.getId(), List.of()).stream()
                                                                .map(st -> new RoadmapDtos.SubtopicNode(
                                                                        st.getId(), st.getTopicId(), st.getName(),
                                                                        st.getEstimatedMinutes(), st.getStatus(), st.getSortOrder()
                                                                )).toList(),
                                                        taskByTopic.getOrDefault(t.getId(), List.of()).stream()
                                                                .map(tk -> new RoadmapDtos.LearningTaskNode(
                                                                        tk.getId(), tk.getTopicId(), tk.getSubtopicId(),
                                                                        tk.getTitle(), tk.getTaskType(),
                                                                        tk.getEstimatedMinutes(), tk.getStatus(), tk.getSortOrder()
                                                                )).toList()
                                                )).toList()
                                )).toList()
                )).toList();

        List<RoadmapDtos.DependencyResponse> depResponses = deps.stream()
                .map(d -> new RoadmapDtos.DependencyResponse(
                        d.getId(), d.getRoadmapId(), d.getSourceType(), d.getSourceId(), d.getDependsOnType(), d.getDependsOnId()
                )).toList();

        return new RoadmapDtos.RoadmapTreeResponse(toSummary(userId, roadmap), phaseNodes, depResponses);
    }

    @Transactional
    public RoadmapDtos.RoadmapSummaryResponse create(UUID userId, RoadmapDtos.RoadmapRequest request) {
        Roadmap r = new Roadmap();
        r.setUserId(userId);
        applyRoadmap(userId, r, request);
        return toSummary(userId, roadmapRepository.save(r));
    }

    @Transactional
    public RoadmapDtos.RoadmapSummaryResponse update(UUID userId, UUID id, RoadmapDtos.RoadmapRequest request) {
        Roadmap r = findOwned(userId, id);
        applyRoadmap(userId, r, request);
        return toSummary(userId, roadmapRepository.save(r));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Roadmap r = findOwned(userId, id);
        r.setDeletedAt(Instant.now());
        roadmapRepository.save(r);
    }

    @Transactional
    public RoadmapPhase addPhase(UUID userId, UUID roadmapId, RoadmapDtos.PhaseRequest req) {
        findOwned(userId, roadmapId);
        RoadmapPhase p = new RoadmapPhase();
        p.setUserId(userId);
        p.setRoadmapId(roadmapId);
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setDeadline(req.deadline());
        p.setSortOrder(req.sortOrder() != null ? req.sortOrder()
                : phaseRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId).size());
        return phaseRepository.save(p);
    }

    @Transactional
    public Subject addSubject(UUID userId, UUID phaseId, RoadmapDtos.SubjectRequest req) {
        RoadmapPhase phase = phaseRepository.findByIdAndUserId(phaseId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Phase not found."));
        Subject s = new Subject();
        s.setUserId(userId);
        s.setRoadmapId(phase.getRoadmapId());
        s.setPhaseId(phase.getId());
        s.setName(req.name().trim());
        s.setDescription(req.description());
        s.setDeadline(req.deadline());
        s.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 0);
        return subjectRepository.save(s);
    }

    @Transactional
    public Topic addTopic(UUID userId, UUID subjectId, RoadmapDtos.TopicRequest req) {
        Subject subject = subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        Topic t = new Topic();
        t.setUserId(userId);
        t.setRoadmapId(subject.getRoadmapId());
        t.setSubjectId(subject.getId());
        t.setName(req.name().trim());
        t.setDescription(req.description());
        t.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 0);
        t.setEstimatedMinutes(req.estimatedMinutes() != null ? req.estimatedMinutes() : 60);
        t.setPracticeRequired(Boolean.TRUE.equals(req.practiceRequired()));
        t.setRevisionRequired(req.revisionRequired() == null || req.revisionRequired());
        t.setDeadline(req.deadline());
        t.setStatus(req.status() != null ? req.status() : "NOT_STARTED");
        t = topicRepository.save(t);
        recalculateRoadmapRollups(userId, subject.getRoadmapId());
        return t;
    }

    @Transactional
    public Subtopic addSubtopic(UUID userId, UUID topicId, RoadmapDtos.SubtopicRequest req) {
        Topic topic = topicRepository.findByIdAndUserId(topicId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found."));
        Subtopic st = new Subtopic();
        st.setUserId(userId);
        st.setRoadmapId(topic.getRoadmapId());
        st.setTopicId(topic.getId());
        st.setName(req.name().trim());
        st.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 0);
        st.setEstimatedMinutes(req.estimatedMinutes() != null ? req.estimatedMinutes() : 30);
        st.setStatus(req.status() != null ? req.status() : "NOT_STARTED");
        return subtopicRepository.save(st);
    }

    @Transactional
    public LearningTask addTask(UUID userId, UUID topicId, RoadmapDtos.LearningTaskRequest req) {
        Topic topic = topicRepository.findByIdAndUserId(topicId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found."));
        LearningTask tk = new LearningTask();
        tk.setUserId(userId);
        tk.setRoadmapId(topic.getRoadmapId());
        tk.setTopicId(topic.getId());
        tk.setSubtopicId(req.subtopicId());
        tk.setTitle(req.title().trim());
        tk.setTaskType(req.taskType() != null ? req.taskType() : "STUDY");
        tk.setEstimatedMinutes(req.estimatedMinutes() != null ? req.estimatedMinutes() : 30);
        tk.setStatus(req.status() != null ? req.status() : "NOT_STARTED");
        tk.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 0);
        return taskRepository.save(tk);
    }

    @Transactional
    public Topic updateTopicProgress(UUID userId, UUID topicId, RoadmapDtos.TopicProgressRequest req) {
        Topic topic = topicRepository.findByIdAndUserId(topicId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found."));
        topic.setStatus(req.status());
        if (req.actualMinutes() != null) {
            topic.setActualMinutes(req.actualMinutes());
        }
        topic = topicRepository.save(topic);

        TopicProgress progress = topicProgressRepository.findByTopicIdAndUserId(topicId, userId)
                .orElseGet(() -> {
                    TopicProgress tp = new TopicProgress();
                    tp.setUserId(userId);
                    tp.setTopicId(topicId);
                    return tp;
                });
        progress.setStatus(req.status());
        int pct = req.completionPercent() != null ? req.completionPercent()
                : ("COMPLETED".equals(req.status()) ? 100 : "IN_PROGRESS".equals(req.status()) ? 50 : 0);
        progress.setCompletionPercent(pct);
        progress.setActualMinutes(topic.getActualMinutes());
        if (req.notes() != null) progress.setNotes(req.notes());
        if ("COMPLETED".equals(req.status())) {
            progress.setCompletedAt(Instant.now());
        } else {
            progress.setCompletedAt(null);
        }
        topicProgressRepository.save(progress);

        recalculateRoadmapRollups(userId, topic.getRoadmapId());
        return topic;
    }

    @Transactional
    public RoadmapDependency addDependency(UUID userId, RoadmapDtos.DependencyRequest req) {
        findOwned(userId, req.roadmapId());
        if (req.sourceId().equals(req.dependsOnId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_DEPENDENCY", "An item cannot depend on itself.");
        }
        RoadmapDependency d = new RoadmapDependency();
        d.setUserId(userId);
        d.setRoadmapId(req.roadmapId());
        d.setSourceType(req.sourceType());
        d.setSourceId(req.sourceId());
        d.setDependsOnType(req.dependsOnType());
        d.setDependsOnId(req.dependsOnId());
        return dependencyRepository.save(d);
    }

    @Transactional
    public void deleteDependency(UUID userId, UUID id) {
        RoadmapDependency d = dependencyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Dependency not found."));
        dependencyRepository.delete(d);
    }

    @Transactional
    public void recalculateRoadmapRollups(UUID userId, UUID roadmapId) {
        Roadmap roadmap = findOwned(userId, roadmapId);
        List<Topic> topics = topicRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(roadmapId, userId);
        int est = topics.stream().mapToInt(Topic::getEstimatedMinutes).sum();
        int act = topics.stream().mapToInt(Topic::getActualMinutes).sum();
        long completed = topics.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
        int pct = topics.isEmpty() ? 0 : (int) Math.round((completed * 100.0) / topics.size());

        roadmap.setEstimatedMinutes(est);
        roadmap.setActualMinutes(act);
        roadmap.setProgressPercent(pct);
        roadmapRepository.save(roadmap);
    }

    public Roadmap findOwned(UUID userId, UUID id) {
        return roadmapRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap not found."));
    }

    private void applyRoadmap(UUID userId, Roadmap r, RoadmapDtos.RoadmapRequest req) {
        r.setName(req.name().trim());
        r.setDescription(req.description() != null ? req.description().trim() : null);
        r.setCategory(req.category() != null ? req.category().trim() : null);
        if (req.lifeAreaId() != null) {
            lifeAreaService.findOwned(userId, req.lifeAreaId());
            r.setLifeAreaId(req.lifeAreaId());
        } else {
            r.setLifeAreaId(null);
        }
        if (req.goalId() != null) {
            goalService.findOwned(userId, req.goalId());
            r.setGoalId(req.goalId());
        } else {
            r.setGoalId(null);
        }
        r.setStartDate(req.startDate());
        r.setDeadline(req.deadline());
        if (req.priority() != null) r.setPriority(req.priority());
        if (req.status() != null) r.setStatus(req.status());
    }

    public RoadmapDtos.RoadmapSummaryResponse toSummary(UUID userId, Roadmap r) {
        List<Topic> topics = topicRepository.findByRoadmapIdAndUserIdOrderBySortOrderAscCreatedAtAsc(r.getId(), userId);
        int completedCount = (int) topics.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
        return new RoadmapDtos.RoadmapSummaryResponse(
                r.getId(), r.getLifeAreaId(), r.getGoalId(), r.getSourceDocumentId(),
                r.getName(), r.getDescription(), r.getCategory(),
                r.getStartDate(), r.getDeadline(), r.getPriority(), r.getStatus(),
                r.getEstimatedMinutes(), r.getActualMinutes(), r.getProgressPercent(),
                topics.size(), completedCount, r.getCreatedAt(), r.getUpdatedAt()
        );
    }
}

