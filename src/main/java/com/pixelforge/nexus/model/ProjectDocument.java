package com.pixelforge.nexus.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@Document(collection = "project_documents")
public class ProjectDocument {

    @Id
    private String id;

    private String projectId;
    private String uploadedById;

    private String originalFileName;
    private String storedFileName;   // UUID-based, on-disk name
    private String contentType;
    private long fileSize;
    private String description;

    private int version = 1;         // incremented when same filename re-uploaded

    @CreatedDate
    private Instant uploadedAt;

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
