package com.orbit.documents;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbit.common.exception.ApiException;
import com.orbit.common.exception.ResourceNotFoundException;
import com.orbit.common.storage.FileStorageService;
import com.orbit.goals.GoalService;
import com.orbit.lifeareas.LifeAreaService;
import com.orbit.roadmaps.LearningTask;
import com.orbit.roadmaps.LearningTaskRepository;
import com.orbit.roadmaps.Roadmap;
import com.orbit.roadmaps.RoadmapPhase;
import com.orbit.roadmaps.RoadmapPhaseRepository;
import com.orbit.roadmaps.RoadmapRepository;
import com.orbit.roadmaps.RoadmapService;
import com.orbit.roadmaps.Subject;
import com.orbit.roadmaps.SubjectRepository;
import com.orbit.roadmaps.Subtopic;
import com.orbit.roadmaps.SubtopicRepository;
import com.orbit.roadmaps.Topic;
import com.orbit.roadmaps.TopicRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentImportService {

    private static final long MAX_FILE_BYTES = 15L * 1024L * 1024L; // 15 MB

    private final ImportedDocumentRepository documentRepository;
    private final FileStorageService fileStorageService;
    private final TextExtractor textExtractor;
    private final ObjectMapper objectMapper;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapPhaseRepository phaseRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final SubtopicRepository subtopicRepository;
    private final LearningTaskRepository taskRepository;
    private final RoadmapService roadmapService;
    private final LifeAreaService lifeAreaService;
    private final GoalService goalService;

    public DocumentImportService(
            ImportedDocumentRepository documentRepository,
            FileStorageService fileStorageService,
            TextExtractor textExtractor,
            ObjectMapper objectMapper,
            RoadmapRepository roadmapRepository,
            RoadmapPhaseRepository phaseRepository,
            SubjectRepository subjectRepository,
            TopicRepository topicRepository,
            SubtopicRepository subtopicRepository,
            LearningTaskRepository taskRepository,
            RoadmapService roadmapService,
            LifeAreaService lifeAreaService,
            GoalService goalService
    ) {
        this.documentRepository = documentRepository;
        this.fileStorageService = fileStorageService;
        this.textExtractor = textExtractor;
        this.objectMapper = objectMapper;
        this.roadmapRepository = roadmapRepository;
        this.phaseRepository = phaseRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.subtopicRepository = subtopicRepository;
        this.taskRepository = taskRepository;
        this.roadmapService = roadmapService;
        this.lifeAreaService = lifeAreaService;
        this.goalService = goalService;
    }

    @Transactional
    public DocumentDtos.DocumentResponse uploadAndParse(UUID userId, MultipartFile file, String customName, String category) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Please select a non-empty file.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE", "Maximum file size is 15 MB.");
        }
        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "roadmap.txt";
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_READ_ERROR", "Unable to read uploaded file.");
        }

        String defaultTitle = (customName != null && !customName.isBlank())
                ? customName.trim()
                : stripExtension(originalFilename);

        TextExtractor.ExtractedContent extracted = textExtractor.extract(originalFilename, bytes);
        HeuristicRoadmapParser.ParseOutput parsed = extracted.tabular()
                ? HeuristicRoadmapParser.parseTabular(defaultTitle, category, extracted.rows())
                : HeuristicRoadmapParser.parseText(defaultTitle, category, extracted.text());

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        return saveDocumentRecord(userId, originalFilename, contentType, bytes, parsed);
    }

    @Transactional
    public DocumentDtos.DocumentResponse parseRawText(UUID userId, DocumentDtos.ParseTextRequest request) {
        byte[] bytes = request.rawText().getBytes(StandardCharsets.UTF_8);
        HeuristicRoadmapParser.ParseOutput parsed = HeuristicRoadmapParser.parseText(
                request.roadmapName(), request.category(), request.rawText()
        );
        return saveDocumentRecord(userId, request.roadmapName().trim() + ".md", "text/markdown", bytes, parsed);
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.DocumentResponse> list(UUID userId) {
        return documentRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentDtos.DocumentResponse get(UUID userId, UUID docId) {
        return toResponse(findOwned(userId, docId));
    }

    @Transactional
    public DocumentDtos.DocumentResponse updatePreview(
            UUID userId, UUID docId, DocumentDtos.ParsedRoadmapPreview editedPreview
    ) {
        ImportedDocument doc = findOwned(userId, docId);
        if (doc.getCommittedRoadmapId() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_COMMITTED",
                    "This import has already been saved as a roadmap.");
        }
        doc.setPreviewJson(writeJson(editedPreview));
        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public Roadmap commitToRoadmap(UUID userId, UUID docId, DocumentDtos.CommitDocumentRequest request) {
        ImportedDocument doc = findOwned(userId, docId);
        if (doc.getCommittedRoadmapId() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_COMMITTED",
                    "This document has already been imported as a roadmap.");
        }

        DocumentDtos.ParsedRoadmapPreview preview = (request != null && request.editedPreview() != null)
                ? request.editedPreview()
                : readPreview(doc.getPreviewJson());

        if (preview == null || preview.phases() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PREVIEW", "Roadmap preview is empty.");
        }

        if (request != null && request.lifeAreaId() != null) {
            lifeAreaService.findOwned(userId, request.lifeAreaId());
        }
        if (request != null && request.goalId() != null) {
            goalService.findOwned(userId, request.goalId());
        }

        // Never overwrite existing roadmaps — always create a brand new roadmap entity
        Roadmap roadmap = new Roadmap();
        roadmap.setUserId(userId);
        roadmap.setSourceDocumentId(doc.getId());
        roadmap.setName(preview.roadmapName() != null && !preview.roadmapName().isBlank()
                ? preview.roadmapName().trim() : "Imported Roadmap");
        roadmap.setDescription(preview.description());
        roadmap.setCategory(preview.category());
        roadmap.setLifeAreaId(request != null ? request.lifeAreaId() : null);
        roadmap.setGoalId(request != null ? request.goalId() : null);
        roadmap.setPriority(request != null && request.priority() != null ? request.priority() : "MEDIUM");
        roadmap.setStartDate(request != null ? request.startDate() : null);
        roadmap.setDeadline(request != null && request.deadline() != null ? request.deadline() : preview.deadline());
        roadmap.setStatus("ACTIVE");
        roadmap.setProgressPercent(0);
        roadmap = roadmapRepository.save(roadmap);

        int phaseOrder = 0;
        for (DocumentDtos.ParsedPhase pDto : preview.phases()) {
            RoadmapPhase phase = new RoadmapPhase();
            phase.setUserId(userId);
            phase.setRoadmapId(roadmap.getId());
            phase.setName(pDto.name() != null && !pDto.name().isBlank() ? pDto.name().trim() : "Phase " + (phaseOrder + 1));
            phase.setSortOrder(phaseOrder++);
            phase = phaseRepository.save(phase);

            int subjectOrder = 0;
            for (DocumentDtos.ParsedSubject sDto : safeList(pDto.subjects())) {
                Subject subject = new Subject();
                subject.setUserId(userId);
                subject.setRoadmapId(roadmap.getId());
                subject.setPhaseId(phase.getId());
                subject.setName(sDto.name() != null && !sDto.name().isBlank() ? sDto.name().trim() : "General");
                subject.setSortOrder(subjectOrder++);
                subject = subjectRepository.save(subject);

                int topicOrder = 0;
                for (DocumentDtos.ParsedTopic tDto : safeList(sDto.topics())) {
                    Topic topic = new Topic();
                    topic.setUserId(userId);
                    topic.setRoadmapId(roadmap.getId());
                    topic.setSubjectId(subject.getId());
                    topic.setName(tDto.name() != null ? tDto.name().trim() : "Topic " + (topicOrder + 1));
                    topic.setEstimatedMinutes(Math.max(5, tDto.estimatedMinutes()));
                    topic.setPracticeRequired(tDto.practiceRequired());
                    topic.setRevisionRequired(tDto.revisionRequired());
                    topic.setDeadline(tDto.deadline());
                    topic.setStatus("NOT_STARTED"); // NEVER auto-mark imported topics completed
                    topic.setSortOrder(topicOrder++);
                    topic = topicRepository.save(topic);

                    int subOrder = 0;
                    for (DocumentDtos.ParsedSubtopic stDto : safeList(tDto.subtopics())) {
                        Subtopic sub = new Subtopic();
                        sub.setUserId(userId);
                        sub.setRoadmapId(roadmap.getId());
                        sub.setTopicId(topic.getId());
                        sub.setName(stDto.name());
                        sub.setEstimatedMinutes(Math.max(5, stDto.estimatedMinutes()));
                        sub.setStatus("NOT_STARTED");
                        sub.setSortOrder(subOrder++);
                        subtopicRepository.save(sub);
                    }

                    int tkOrder = 0;
                    for (DocumentDtos.ParsedTask tkDto : safeList(tDto.tasks())) {
                        LearningTask task = new LearningTask();
                        task.setUserId(userId);
                        task.setRoadmapId(roadmap.getId());
                        task.setTopicId(topic.getId());
                        task.setTitle(tkDto.title());
                        task.setTaskType(tkDto.taskType() != null ? tkDto.taskType() : "STUDY");
                        task.setEstimatedMinutes(Math.max(5, tkDto.estimatedMinutes()));
                        task.setStatus("NOT_STARTED");
                        task.setSortOrder(tkOrder++);
                        taskRepository.save(task);
                    }
                }
            }
        }

        roadmapService.recalculateRoadmapRollups(userId, roadmap.getId());
        doc.setCommittedRoadmapId(roadmap.getId());
        doc.setExtractionStatus("COMMITTED");
        doc.setPreviewJson(writeJson(preview));
        documentRepository.save(doc);

        return roadmap;
    }

    @Transactional(readOnly = true)
    public String getDownloadUrl(UUID userId, UUID docId) {
        ImportedDocument doc = findOwned(userId, docId);
        return fileStorageService.createSignedDownloadUrl(doc.getStorageKey(), Duration.ofMinutes(15));
    }

    private DocumentDtos.DocumentResponse saveDocumentRecord(
            UUID userId,
            String filename,
            String contentType,
            byte[] bytes,
            HeuristicRoadmapParser.ParseOutput parsed
    ) {
        FileStorageService.StoredObject stored = fileStorageService.store(
                userId.toString(), filename, contentType, new ByteArrayInputStream(bytes), bytes.length
        );

        boolean duplicateHash = documentRepository.existsByUserIdAndSha256HashAndDeletedAtIsNull(userId, stored.sha256Hash());
        boolean duplicateName = roadmapRepository.existsByUserIdAndNameIgnoreCaseAndDeletedAtIsNull(
                userId, parsed.preview().roadmapName()
        );

        List<String> warnings = new ArrayList<>(parsed.warnings());
        if (duplicateHash) {
            warnings.add("An identical file was previously uploaded. Importing will create a separate new roadmap.");
        }
        if (duplicateName) {
            warnings.add("A roadmap named \"" + parsed.preview().roadmapName() + "\" already exists. Existing roadmap will NOT be overwritten.");
        }

        ImportedDocument doc = new ImportedDocument();
        doc.setUserId(userId);
        doc.setOriginalFilename(filename);
        doc.setMimeType(contentType);
        doc.setSizeBytes(stored.sizeBytes());
        doc.setSha256Hash(stored.sha256Hash());
        doc.setStorageKey(stored.storageKey());
        doc.setExtractionStatus("PREVIEW_READY");
        doc.setExtractionMethod("HEURISTIC");
        doc.setDuplicateDetected(duplicateHash || duplicateName);
        doc.setPreviewJson(writeJson(parsed.preview()));
        doc.setWarningsJson(writeJson(warnings));
        return toResponse(documentRepository.save(doc));
    }

    private ImportedDocument findOwned(UUID userId, UUID id) {
        return documentRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Imported document not found."));
    }

    private DocumentDtos.DocumentResponse toResponse(ImportedDocument doc) {
        return new DocumentDtos.DocumentResponse(
                doc.getId(), doc.getOriginalFilename(), doc.getMimeType(), doc.getSizeBytes(),
                doc.getSha256Hash(), doc.getExtractionStatus(), doc.getExtractionMethod(),
                doc.isDuplicateDetected(), doc.getCommittedRoadmapId(),
                readPreview(doc.getPreviewJson()), readWarnings(doc.getWarningsJson()),
                doc.getCreatedAt()
        );
    }

    private DocumentDtos.ParsedRoadmapPreview readPreview(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, DocumentDtos.ParsedRoadmapPreview.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private List<String> readWarnings(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "JSON_ERROR", "Failed to serialize preview.");
        }
    }

    private String stripExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}

