package com.orbit.lifeareas;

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
@RequestMapping("/api/v1/life-areas")
public class LifeAreaController {

    private final LifeAreaService lifeAreaService;
    private final CurrentUserProvider currentUserProvider;

    public LifeAreaController(LifeAreaService lifeAreaService, CurrentUserProvider currentUserProvider) {
        this.lifeAreaService = lifeAreaService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<LifeAreaDtos.LifeAreaResponse> list() {
        return lifeAreaService.list(currentUserProvider.getUserId());
    }

    @GetMapping("/{id}")
    public LifeAreaDtos.LifeAreaResponse get(@PathVariable UUID id) {
        return lifeAreaService.get(currentUserProvider.getUserId(), id);
    }

    @PostMapping
    public ResponseEntity<LifeAreaDtos.LifeAreaResponse> create(@Valid @RequestBody LifeAreaDtos.LifeAreaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifeAreaService.create(currentUserProvider.getUserId(), request));
    }

    @PutMapping("/{id}")
    public LifeAreaDtos.LifeAreaResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody LifeAreaDtos.LifeAreaRequest request
    ) {
        return lifeAreaService.update(currentUserProvider.getUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        lifeAreaService.delete(currentUserProvider.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/analytics")
    public LifeAreaDtos.LifeAreaAnalyticsResponse getAnalytics(@PathVariable UUID id) {
        return lifeAreaService.getAnalytics(currentUserProvider.getUserId(), id);
    }
}

