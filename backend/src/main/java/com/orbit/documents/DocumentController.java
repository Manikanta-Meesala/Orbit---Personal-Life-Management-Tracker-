package com.orbit.documents;

import com.orbit.common.security.CurrentUserProvider;
import com.orbit.roadmaps.RoadmapDtos;
import com.orbit.roadmaps.RoadmapService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentImportService documentImportService;
    private final RoadmapService roadmapService;
    private final CurrentUserProvider currentUserProvider;

    public DocumentController(
            DocumentImportService documentImportService,
            RoadmapService roadmapService,
            CurrentUserProvider currentUserProvider
    ) {
        this.documentImportService = documentImportService;
        this.roadmapService = roadmapService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<DocumentDtos.DocumentResponse> list() {
        return documentImportService.list(currentUserProvider.getUserId());
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentDtos.DocumentResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String roadmapName,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentImportService.uploadAndParse(currentUserProvider.getUserId(), file, roadmapName, category));
    }

    @PostMapping("/parse-text")
    public ResponseEntity<DocumentDtos.DocumentResponse> parseText(
            @Valid @RequestBody DocumentDtos.ParseTextRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentImportService.parseRawText(currentUserProvider.getUserId(), request));
    }

    @GetMapping("/{id}/preview")
    public DocumentDtos.DocumentResponse getPreview(@PathVariable UUID id) {
        return documentImportService.get(currentUserProvider.getUserId(), id);
    }

    @PutMapping("/{id}/preview")
    public DocumentDtos.DocumentResponse updatePreview(
            @PathVariable UUID id,
            @RequestBody DocumentDtos.ParsedRoadmapPreview preview
    ) {
        return documentImportService.updatePreview(currentUserProvider.getUserId(), id, preview);
    }

    @PostMapping("/{id}/commit")
    public ResponseEntity<RoadmapDtos.RoadmapTreeResponse> commit(
            @PathVariable UUID id,
            @RequestBody(required = false) DocumentDtos.CommitDocumentRequest request
    ) {
        UUID userId = currentUserProvider.getUserId();
        var roadmap = documentImportService.commitToRoadmap(userId, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(roadmapService.getTree(userId, roadmap.getId()));
    }

    @GetMapping("/{id}/download-url")
    public Map<String, String> downloadUrl(@PathVariable UUID id) {
        String url = documentImportService.getDownloadUrl(currentUserProvider.getUserId(), id);
        return Map.of("url", url);
    }
}

