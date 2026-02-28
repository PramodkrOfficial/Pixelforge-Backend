package com.pixelforge.nexus.controller;

import com.pixelforge.nexus.dto.ApiResponse;
import com.pixelforge.nexus.dto.UserDtos;
import com.pixelforge.nexus.model.AuditLog;
import com.pixelforge.nexus.security.UserDetailsImpl;
import com.pixelforge.nexus.service.AuditService;
import com.pixelforge.nexus.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Admin-only user management and audit log endpoints")
public class AdminController {

    private final UserService userService;
    private final AuditService auditService;

    @PostMapping("/users")
    @Operation(summary = "Create a new team member account")
    public ResponseEntity<ApiResponse<UserDtos.UserResponse>> createUser(
            @Valid @RequestBody UserDtos.CreateUserRequest req,
            @AuthenticationPrincipal UserDetailsImpl admin) {
        return ResponseEntity.ok(ApiResponse.ok(userService.createUser(req, admin.getId())));
    }

    @GetMapping("/users")
    @Operation(summary = "List all users")
    public ResponseEntity<ApiResponse<List<UserDtos.UserResponse>>> listUsers() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getAll()));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserDtos.UserResponse>> getUser(@PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getById(userId)));
    }

    @PutMapping("/users/{userId}")
    @Operation(summary = "Update user details or role")
    public ResponseEntity<ApiResponse<UserDtos.UserResponse>> updateUser(
            @PathVariable String userId,
            @RequestBody UserDtos.UpdateUserRequest req,
            @AuthenticationPrincipal UserDetailsImpl admin) {
        return ResponseEntity.ok(ApiResponse.ok(userService.updateUser(userId, req, admin.getId())));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "View recent audit logs (paginated)")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getRecent(page, size)));
    }
}
