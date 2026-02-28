package com.pixelforge.nexus.repository;

import com.pixelforge.nexus.model.ProjectDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectDocumentRepository extends MongoRepository<ProjectDocument, String> {
    List<ProjectDocument> findByProjectIdOrderByUploadedAtDesc(String projectId);
    Optional<ProjectDocument> findTopByProjectIdAndOriginalFileNameOrderByVersionDesc(String projectId, String fileName);
    long countByProjectId(String projectId);
    void deleteByProjectId(String projectId);
}
