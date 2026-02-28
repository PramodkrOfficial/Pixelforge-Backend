package com.pixelforge.nexus.service;

import com.pixelforge.nexus.model.ProjectDocument;
import com.pixelforge.nexus.repository.ProjectDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final ProjectDocumentRepository docRepository;
    private final AuditService auditService;

    @Value("${app.upload.dir}")
    private String uploadDir;

    // Strict whitelist of allowed extensions and MIME types
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "png", "jpg", "jpeg", "gif", "zip", "csv"
    );
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "text/plain", "text/markdown", "text/csv",
            "image/png", "image/jpeg", "image/gif",
            "application/zip"
    );
    private static final long MAX_BYTES = 10 * 1024 * 1024; // 10 MB

    public ProjectDocument upload(String projectId, String uploadedById,
                                   MultipartFile file, String description) throws IOException {
        validateFile(file);

        String originalName = sanitizeFileName(Objects.requireNonNull(file.getOriginalFilename()));
        String ext = FilenameUtils.getExtension(originalName).toLowerCase();
        String storedName = UUID.randomUUID() + "." + ext;

        // Create project-scoped subdirectory
        Path dir = Paths.get(uploadDir, projectId);
        Files.createDirectories(dir);
        Files.copy(file.getInputStream(), dir.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);

        // Version tracking — find current max version for this filename
        int version = docRepository
                .findTopByProjectIdAndOriginalFileNameOrderByVersionDesc(projectId, originalName)
                .map(d -> d.getVersion() + 1)
                .orElse(1);

        var doc = new ProjectDocument();
        doc.setProjectId(projectId);
        doc.setUploadedById(uploadedById);
        doc.setOriginalFileName(originalName);
        doc.setStoredFileName(storedName);
        doc.setContentType(file.getContentType());
        doc.setFileSize(file.getSize());
        doc.setDescription(description);
        doc.setVersion(version);

        var saved = docRepository.save(doc);
        auditService.log(uploadedById, null, "DOCUMENT_UPLOADED", "DOCUMENT", saved.getId(),
                originalName + " v" + version + " → project " + projectId);
        return saved;
    }

    public List<ProjectDocument> listByProject(String projectId) {
        return docRepository.findByProjectIdOrderByUploadedAtDesc(projectId);
    }

    public Resource download(String documentId) throws MalformedURLException {
        var doc = findById(documentId);
        Path path = Paths.get(uploadDir, doc.getProjectId(), doc.getStoredFileName());
        var resource = new UrlResource(path.toUri());
        if (!resource.exists()) throw new NoSuchElementException("File not found on storage");
        return resource;
    }

    public ProjectDocument findById(String id) {
        return docRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Document not found: " + id));
    }

    public void delete(String documentId, String userId) throws IOException {
        var doc = findById(documentId);
        Path path = Paths.get(uploadDir, doc.getProjectId(), doc.getStoredFileName());
        Files.deleteIfExists(path);
        docRepository.delete(doc);
        auditService.log(userId, null, "DOCUMENT_DELETED", "DOCUMENT", documentId,
                "Deleted: " + doc.getOriginalFileName());
    }

    // ── Validation ────────────────────────────────────────────────────────
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("File is empty");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("File exceeds 10 MB limit");

        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Missing filename");
        if (name.contains("..") || name.contains("/") || name.contains("\\"))
            throw new IllegalArgumentException("Illegal filename");

        String ext = FilenameUtils.getExtension(name).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext))
            throw new IllegalArgumentException("File type not permitted: " + ext);

        String mime = file.getContentType();
        if (mime != null && !ALLOWED_MIME_TYPES.contains(mime))
            throw new IllegalArgumentException("MIME type not permitted: " + mime);
    }

    private String sanitizeFileName(String name) {
        // Strip directory traversal, keep only filename
        return Paths.get(name).getFileName().toString()
                .replaceAll("[^a-zA-Z0-9._\\-]", "_");
    }
}
