package com.orbit.roadmaps;

import com.orbit.common.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class RoadmapController {

    private final RoadmapService roadmapService;
    private final CurrentUserProvider currentUserProvider;

    public RoadmapController(RoadmapService roadmapService, CurrentUserProvider currentUserProvider) {
        this.roadmapService = roadmapService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/roadmaps")
    public List<RoadmapDtos.RoadmapSummaryResponse> list() {
        return roadmapService.list(currentUserProvider.getUserId());
    }

    @GetMapping("/roadmaps/{id}")
    public RoadmapDtos.RoadmapTreeResponse getTree(@PathVariable UUID id) {
        return roadmapService.getTree(currentUserProvider.getUserId(), id);
    }

    @GetMapping("/roadmaps/{id}/tree")
    public RoadmapDtos.RoadmapTreeResponse getTreeAlias(@PathVariable UUID id) {
        return roadmapService.getTree(currentUserProvider.getUserId(), id);
    }

    @PostMapping("/roadmaps")
    public ResponseEntity<RoadmapDtos.RoadmapSummaryResponse> create(@Valid @RequestBody RoadmapDtos.RoadmapRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.create(currentUserProvider.getUserId(), request));
    }

    @PutMapping("/roadmaps/{id}")
    public RoadmapDtos.RoadmapSummaryResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody RoadmapDtos.RoadmapRequest request
    ) {
        return roadmapService.update(currentUserProvider.getUserId(), id, request);
    }

    @DeleteMapping("/roadmaps/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        roadmapService.delete(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/roadmaps/{id}/phases")
    public ResponseEntity<RoadmapPhase> addPhase(
            @PathVariable UUID id,
            @Valid @RequestBody RoadmapDtos.PhaseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addPhase(currentUserProvider.getUserId(), id, request));
    }

    @PostMapping("/phases/{phaseId}/subjects")
    public ResponseEntity<Subject> addSubject(
            @PathVariable UUID phaseId,
            @Valid @RequestBody RoadmapDtos.SubjectRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addSubject(currentUserProvider.getUserId(), phaseId, request));
    }

    @PostMapping("/subjects/{subjectId}/topics")
    public ResponseEntity<Topic> addTopic(
            @PathVariable UUID subjectId,
            @Valid @RequestBody RoadmapDtos.TopicRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addTopic(currentUserProvider.getUserId(), subjectId, request));
    }

    @PostMapping("/topics/{topicId}/subtopics")
    public ResponseEntity<Subtopic> addSubtopic(
            @PathVariable UUID topicId,
            @Valid @RequestBody RoadmapDtos.SubtopicRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addSubtopic(currentUserProvider.getUserId(), topicId, request));
    }

    @PostMapping("/topics/{topicId}/tasks")
    public ResponseEntity<LearningTask> addTask(
            @PathVariable UUID topicId,
            @Valid @RequestBody RoadmapDtos.LearningTaskRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addTask(currentUserProvider.getUserId(), topicId, request));
    }

    @PutMapping("/topics/{topicId}/progress")
    public Topic updateTopicProgress(
            @PathVariable UUID topicId,
            @Valid @RequestBody RoadmapDtos.TopicProgressRequest request
    ) {
        return roadmapService.updateTopicProgress(currentUserProvider.getUserId(), topicId, request);
    }

    @PostMapping("/roadmaps/dependencies")
    public ResponseEntity<RoadmapDependency> addDependency(@Valid @RequestBody RoadmapDtos.DependencyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.addDependency(currentUserProvider.getUserId(), request));
    }

    @DeleteMapping("/roadmaps/dependencies/{id}")
    public ResponseEntity<Void> deleteDependency(@PathVariable UUID id) {
        roadmapService.deleteDependency(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}

