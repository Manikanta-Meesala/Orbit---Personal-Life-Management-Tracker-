package com.orbit.roadmaps;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "subtopics")
public class Subtopic extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "roadmap_id", nullable = false) private UUID roadmapId;
    @Column(name = "topic_id", nullable = false) private UUID topicId;
    @Column(name = "name", nullable = false, length = 200) private String name;
    @Column(name = "sort_order", nullable = false) private int sortOrder = 0;
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes = 30;
    @Column(name = "status", nullable = false, length = 24) private String status = "NOT_STARTED";

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getRoadmapId() { return roadmapId; }
    public void setRoadmapId(UUID roadmapId) { this.roadmapId = roadmapId; }
    public UUID getTopicId() { return topicId; }
    public void setTopicId(UUID topicId) { this.topicId = topicId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

