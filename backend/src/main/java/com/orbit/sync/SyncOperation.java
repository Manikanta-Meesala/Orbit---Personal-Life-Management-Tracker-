package com.orbit.sync;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "sync_operations")
public class SyncOperation extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "client_op_id", nullable = false) private UUID clientOpId;
    @Column(name = "entity_type", nullable = false, length = 40) private String entityType;
    @Column(name = "entity_id") private UUID entityId;
    @Column(name = "operation", nullable = false, length = 24) private String operation;
    @Column(name = "status", nullable = false, length = 24) private String status; // APPLIED, DUPLICATE, CONFLICT
    @Column(name = "payload_json", columnDefinition = "TEXT") private String payloadJson;
    @Column(name = "message", length = 400) private String message;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getClientOpId() { return clientOpId; }
    public void setClientOpId(UUID clientOpId) { this.clientOpId = clientOpId; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}

