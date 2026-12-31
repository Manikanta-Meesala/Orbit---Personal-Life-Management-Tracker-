package com.orbit.recommendations;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "recommendations")
public class Recommendation extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "category", nullable = false, length = 40) private String category;
    @Column(name = "suggested_action", nullable = false, length = 220) private String suggestedAction;
    @Column(name = "reason", nullable = false, length = 500) private String reason;
    @Column(name = "priority", nullable = false, length = 16) private String priority = "MEDIUM";
    @Column(name = "suggested_time", length = 40) private String suggestedTime;
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes = 30;
    @Column(name = "status", nullable = false, length = 16) private String status = "PENDING";
    @Column(name = "source_entity_type", length = 32) private String sourceEntityType;
    @Column(name = "source_entity_id") private UUID sourceEntityId;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSuggestedAction() { return suggestedAction; }
    public void setSuggestedAction(String suggestedAction) { this.suggestedAction = suggestedAction; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getSuggestedTime() { return suggestedTime; }
    public void setSuggestedTime(String suggestedTime) { this.suggestedTime = suggestedTime; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSourceEntityType() { return sourceEntityType; }
    public void setSourceEntityType(String sourceEntityType) { this.sourceEntityType = sourceEntityType; }
    public UUID getSourceEntityId() { return sourceEntityId; }
    public void setSourceEntityId(UUID sourceEntityId) { this.sourceEntityId = sourceEntityId; }
}

