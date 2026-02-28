package com.pixelforge.nexus.controller;

import com.pixelforge.nexus.dto.ApiResponse;
import com.pixelforge.nexus.dto.ProjectDtos;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.security.UserDetailsImpl;
import com.pixelforge.nexus.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Project lifecycle and team assignment")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "List projects visible to the current user")
    public ResponseEntity<ApiResponse<List<ProjectDtos.ProjectResponse>>> list(
            @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(ApiResponse.ok(
            projectService.getForUser(user.getId(), user.getRole())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get project details")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> get(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl user) {
        requireAccess(id, user);
        return ResponseEntity.ok(ApiResponse.ok(projectService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new project (Admin only)")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> create(
            @Valid @RequestBody ProjectDtos.CreateProjectRequest req,
            @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(ApiResponse.ok(projectService.create(req, user.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_LEAD')")
    @Operation(summary = "Update project (Admin or owning Project Lead)")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> update(
            @PathVariable String id,
            @RequestBody ProjectDtos.UpdateProjectRequest req,
            @AuthenticationPrincipal UserDetailsImpl user) {
        requireLeadOrAdmin(id, user);
        return ResponseEntity.ok(ApiResponse.ok(projectService.update(id, req, user.getId())));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mark project as completed (Admin only)")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> complete(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(ApiResponse.ok(projectService.markCompleted(id, user.getId())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive project (Admin only)")
    public ResponseEntity<ApiResponse<Void>> archive(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl user) {
        projectService.archive(id, user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Project archived"));
    }

    // ── Team Assignment ───────────────────────────────────────────────────
    @PostMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_LEAD')")
    @Operation(summary = "Assign a developer to the project")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> assignMember(
            @PathVariable String id,
            @Valid @RequestBody ProjectDtos.AssignMemberRequest req,
            @AuthenticationPrincipal UserDetailsImpl user) {
        requireLeadOrAdmin(id, user);
        return ResponseEntity.ok(ApiResponse.ok(
            projectService.assignMember(id, req.getMemberId(), user.getId())));
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_LEAD')")
    @Operation(summary = "Remove a developer from the project")
    public ResponseEntity<ApiResponse<ProjectDtos.ProjectResponse>> removeMember(
            @PathVariable String id,
            @PathVariable String memberId,
            @AuthenticationPrincipal UserDetailsImpl user) {
        requireLeadOrAdmin(id, user);
        return ResponseEntity.ok(ApiResponse.ok(
            projectService.removeMember(id, memberId, user.getId())));
    }

    // ── Guards ────────────────────────────────────────────────────────────
    private void requireAccess(String projectId, UserDetailsImpl user) {
        if (!projectService.canAccess(projectId, user.getId(), user.getRole()))
            throw new org.springframework.security.access.AccessDeniedException(
                "You do not have access to this project");
    }

    private void requireLeadOrAdmin(String projectId, UserDetailsImpl user) {
        if (!projectService.isLeadOrAdmin(projectId, user.getId(), user.getRole()))
            throw new org.springframework.security.access.AccessDeniedException(
                "Only the project lead or admin can perform this action");
    }
}
