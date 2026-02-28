package com.pixelforge.nexus.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@Document(collection = "audit_logs")
public class AuditLog {

    @Id
    private String id;

    private String userId;
    private String userEmail;
    private String action;       // e.g. LOGIN, PROJECT_CREATED, DOCUMENT_UPLOADED
    private String resource;     // e.g. USER, PROJECT, DOCUMENT
    private String resourceId;
    private String details;
    private String ipAddress;
    private Instant timestamp = Instant.now();

    public AuditLog(String userId, String userEmail, String action,
                    String resource, String resourceId, String details) {
        this.userId = userId;
        this.userEmail = userEmail;
        this.action = action;
        this.resource = resource;
        this.resourceId = resourceId;
        this.details = details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
