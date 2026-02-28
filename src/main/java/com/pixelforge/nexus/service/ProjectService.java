package com.pixelforge.nexus.service;

import com.pixelforge.nexus.dto.ProjectDtos;
import com.pixelforge.nexus.dto.UserDtos;
import com.pixelforge.nexus.model.Project;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.ProjectDocumentRepository;
import com.pixelforge.nexus.repository.ProjectRepository;
import com.pixelforge.nexus.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectDocumentRepository docRepository;
    private final AuditService auditService;

    // ── CRUD ──────────────────────────────────────────────────────────────
    public ProjectDtos.ProjectResponse create(ProjectDtos.CreateProjectRequest req, String adminId) {
        var project = new Project();
        project.setName(req.getName());
        project.setDescription(req.getDescription());
        project.setDeadline(req.getDeadline());
        project.setCreatedById(adminId);
        project.setStatus(Project.Status.ACTIVE);
        if (req.getLeadId() != null) project.setLeadId(req.getLeadId());

        var saved = projectRepository.save(project);
        auditService.log(adminId, null, "PROJECT_CREATED", "PROJECT", saved.getId(), "Created: " + saved.getName());
        return toResponse(saved);
    }

    public ProjectDtos.ProjectResponse update(String projectId, ProjectDtos.UpdateProjectRequest req, String userId) {
        var project = findById(projectId);
        if (req.getName()        != null) project.setName(req.getName());
        if (req.getDescription() != null) project.setDescription(req.getDescription());
        if (req.getDeadline()    != null) project.setDeadline(req.getDeadline());
        if (req.getLeadId()      != null) project.setLeadId(req.getLeadId());

        var saved = projectRepository.save(project);
        auditService.log(userId, null, "PROJECT_UPDATED", "PROJECT", projectId, "Updated: " + saved.getName());
        return toResponse(saved);
    }

    public ProjectDtos.ProjectResponse markCompleted(String projectId, String adminId) {
        var project = findById(projectId);
        project.setStatus(Project.Status.COMPLETED);
        var saved = projectRepository.save(project);
        auditService.log(adminId, null, "PROJECT_COMPLETED", "PROJECT", projectId, "Completed: " + saved.getName());
        return toResponse(saved);
    }

    public void archive(String projectId, String adminId) {
        var project = findById(projectId);
        project.setStatus(Project.Status.ARCHIVED);
        projectRepository.save(project);
        auditService.log(adminId, null, "PROJECT_ARCHIVED", "PROJECT", projectId, "Archived: " + project.getName());
    }

    // ── Queries ───────────────────────────────────────────────────────────
    public List<ProjectDtos.ProjectResponse> getForUser(String userId, User.Role role) {
        List<Project> projects = switch (role) {
            case ADMIN        -> projectRepository.findAll();
            case PROJECT_LEAD -> projectRepository.findByLeadId(userId);
            case DEVELOPER    -> projectRepository.findByMemberIdsContaining(userId);
        };
        return projects.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProjectDtos.ProjectResponse> getActive() {
        return projectRepository.findByStatus(Project.Status.ACTIVE)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public ProjectDtos.ProjectResponse getById(String id) {
        return toResponse(findById(id));
    }

    // ── Member management ─────────────────────────────────────────────────
    public ProjectDtos.ProjectResponse assignMember(String projectId, String memberId, String requesterId) {
        var project = findById(projectId);
        var member  = userRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + memberId));

        if (member.getRole() != User.Role.DEVELOPER)
            throw new IllegalArgumentException("Only DEVELOPER users can be assigned as project members");
        if (project.getMemberIds().contains(memberId))
            throw new IllegalArgumentException("User is already a project member");

        project.getMemberIds().add(memberId);
        var saved = projectRepository.save(project);
        auditService.log(requesterId, null, "MEMBER_ASSIGNED", "PROJECT", projectId,
                "Assigned " + member.getEmail());
        return toResponse(saved);
    }

    public ProjectDtos.ProjectResponse removeMember(String projectId, String memberId, String requesterId) {
        var project = findById(projectId);
        project.getMemberIds().remove(memberId);
        var saved = projectRepository.save(project);
        auditService.log(requesterId, null, "MEMBER_REMOVED", "PROJECT", projectId, "Removed " + memberId);
        return toResponse(saved);
    }

    // ── Access control helper ─────────────────────────────────────────────
    public boolean canAccess(String projectId, String userId, User.Role role) {
        if (role == User.Role.ADMIN) return true;
        var project = findById(projectId);
        return switch (role) {
            case PROJECT_LEAD -> userId.equals(project.getLeadId());
            case DEVELOPER    -> project.getMemberIds().contains(userId);
            default           -> false;
        };
    }

    public boolean isLeadOrAdmin(String projectId, String userId, User.Role role) {
        if (role == User.Role.ADMIN) return true;
        var project = findById(projectId);
        return role == User.Role.PROJECT_LEAD && userId.equals(project.getLeadId());
    }

    public Project findById(String id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + id));
    }

    // ── Mapping ───────────────────────────────────────────────────────────
    private ProjectDtos.ProjectResponse toResponse(Project p) {
        var r = new ProjectDtos.ProjectResponse();
        r.setId(p.getId());
        r.setName(p.getName());
        r.setDescription(p.getDescription());
        r.setDeadline(p.getDeadline());
        r.setStatus(p.getStatus());
        r.setLeadId(p.getLeadId());
        r.setCreatedAt(p.getCreatedAt());

        if (p.getLeadId() != null) {
            userRepository.findById(p.getLeadId())
                    .ifPresent(lead -> r.setLeadName(lead.getFullName()));
        }

        List<UserDtos.UserResponse> members = p.getMemberIds().stream()
                .map(id -> userRepository.findById(id).map(UserDtos.UserResponse::from).orElse(null))
                .filter(u -> u != null)
                .collect(Collectors.toList());
        r.setMembers(members);
        r.setDocumentCount(docRepository.countByProjectId(p.getId()));
        return r;
    }
}
