package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "roadmap_dependencies")
public class RoadmapDependency extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "roadmap_id", nullable = false) private UUID roadmapId;
    @Column(name = "source_type", nullable = false, length = 24) private String sourceType;
    @Column(name = "source_id", nullable = false) private UUID sourceId;
    @Column(name = "depends_on_type", nullable = false, length = 24) private String dependsOnType;
    @Column(name = "depends_on_id", nullable = false) private UUID dependsOnId;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getRoadmapId() { return roadmapId; }
    public void setRoadmapId(UUID roadmapId) { this.roadmapId = roadmapId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public UUID getSourceId() { return sourceId; }
    public void setSourceId(UUID sourceId) { this.sourceId = sourceId; }
    public String getDependsOnType() { return dependsOnType; }
    public void setDependsOnType(String dependsOnType) { this.dependsOnType = dependsOnType; }
    public UUID getDependsOnId() { return dependsOnId; }
    public void setDependsOnId(UUID dependsOnId) { this.dependsOnId = dependsOnId; }
}

