package com.pixelforge.nexus.controller;

import com.pixelforge.nexus.dto.ApiResponse;
import com.pixelforge.nexus.model.ProjectDocument;
import com.pixelforge.nexus.security.UserDetailsImpl;
import com.pixelforge.nexus.service.DocumentService;
import com.pixelforge.nexus.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Project document upload, listing and download")
public class DocumentController {

    private final DocumentService documentService;
    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "List documents for a project")
    public ResponseEntity<ApiResponse<List<ProjectDocument>>> list(
            @PathVariable String projectId,
            @AuthenticationPrincipal UserDetailsImpl user) {
        requireAccess(projectId, user);
        return ResponseEntity.ok(ApiResponse.ok(documentService.listByProject(projectId)));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_LEAD')")
    @Operation(summary = "Upload a document to the project")
    public ResponseEntity<ApiResponse<ProjectDocument>> upload(
            @PathVariable String projectId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            @AuthenticationPrincipal UserDetailsImpl user) throws IOException {
        requireLeadOrAdmin(projectId, user);
        var doc = documentService.upload(projectId, user.getId(), file, description);
        return ResponseEntity.ok(ApiResponse.ok("Document uploaded", doc));
    }

    @GetMapping("/{docId}/download")
    @Operation(summary = "Download a project document")
    public ResponseEntity<Resource> download(
            @PathVariable String projectId,
            @PathVariable String docId,
            @AuthenticationPrincipal UserDetailsImpl user) throws IOException {
        requireAccess(projectId, user);
        var doc = documentService.findById(docId);
        var resource = documentService.download(docId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                    doc.getContentType() != null ? doc.getContentType() : "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + doc.getOriginalFileName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{docId}")
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_LEAD')")
    @Operation(summary = "Delete a project document")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable String projectId,
            @PathVariable String docId,
            @AuthenticationPrincipal UserDetailsImpl user) throws IOException {
        requireLeadOrAdmin(projectId, user);
        documentService.delete(docId, user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Document deleted"));
    }

    private void requireAccess(String projectId, UserDetailsImpl user) {
        if (!projectService.canAccess(projectId, user.getId(), user.getRole()))
            throw new AccessDeniedException("No access to this project");
    }

    private void requireLeadOrAdmin(String projectId, UserDetailsImpl user) {
        if (!projectService.isLeadOrAdmin(projectId, user.getId(), user.getRole()))
            throw new AccessDeniedException("Only the project lead or admin can perform this action");
    }
}
