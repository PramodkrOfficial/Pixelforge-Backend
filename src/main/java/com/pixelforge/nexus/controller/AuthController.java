package com.pixelforge.nexus.controller;

import com.pixelforge.nexus.dto.ApiResponse;
import com.pixelforge.nexus.dto.AuthDtos;
import com.pixelforge.nexus.dto.UserDtos;
import com.pixelforge.nexus.security.UserDetailsImpl;
import com.pixelforge.nexus.service.AuthService;
import com.pixelforge.nexus.service.UserService;
import dev.samstevens.totp.exceptions.QrGenerationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, signup, MFA and password management")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    // ── Public: Sign Up ────────────────────────────────────────────────────

    /**
     * POST /api/v1/auth/signup
     * Public self-registration. Always assigns DEVELOPER role.
     * Returns 201 Created with account info.
     */
    @PostMapping("/signup")
    @Operation(summary = "Register a new account (public self-registration)")
    public ResponseEntity<ApiResponse<AuthDtos.SignupResponse>> signup(
            @Valid @RequestBody AuthDtos.SignupRequest req) {
        AuthDtos.SignupResponse response = authService.signup(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created", response));
    }

    // ── Public: Login ──────────────────────────────────────────────────────

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email + password")
    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> login(
            @Valid @RequestBody AuthDtos.LoginRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(authService.login(req)));
    }

    @PostMapping("/mfa-verify")
    @Operation(summary = "Complete login with TOTP code")
    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> mfaVerify(
            @Valid @RequestBody AuthDtos.MfaVerifyRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(authService.verifyMfa(req)));
    }

    // ── Authenticated: Current User ───────────────────────────────────────

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current authenticated user info")
    public ResponseEntity<ApiResponse<?>> me(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(ApiResponse.ok(
                java.util.Map.of(
                        "id",         user.getId(),
                        "email",      user.getEmail(),
                        "role",       user.getRole().name(),
                        "mfaEnabled", user.isMfaEnabled()
                )
        ));
    }

    // ── Authenticated: MFA ────────────────────────────────────────────────

    @PostMapping("/mfa/setup")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Generate MFA secret and QR code")
    public ResponseEntity<ApiResponse<AuthDtos.MfaSetupResponse>> mfaSetup(
            @AuthenticationPrincipal UserDetailsImpl user) throws QrGenerationException {
        return ResponseEntity.ok(ApiResponse.ok(authService.setupMfa(user.getId())));
    }

    @PostMapping("/mfa/enable")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Confirm and activate MFA with a valid TOTP code")
    public ResponseEntity<ApiResponse<Void>> mfaEnable(
            @AuthenticationPrincipal UserDetailsImpl user,
            @Valid @RequestBody AuthDtos.MfaEnableRequest req) {
        authService.enableMfa(user.getId(), req);
        return ResponseEntity.ok(ApiResponse.ok("MFA enabled successfully"));
    }

    @PostMapping("/mfa/disable")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Disable MFA for the current user")
    public ResponseEntity<ApiResponse<Void>> mfaDisable(
            @AuthenticationPrincipal UserDetailsImpl user) {
        authService.disableMfa(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("MFA disabled"));
    }

    // ── Authenticated: Password ───────────────────────────────────────────

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Change the authenticated user's password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal UserDetailsImpl user,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest req) {
        authService.changePassword(user.getId(), req);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
    }

    // ── Admin: Pending Approval Management ───────────────────────────────

    /**
     * GET /api/v1/auth/pending-users
     * Lists users who registered but are inactive (pending approval).
     * Only accessible by ADMIN.
     */
    @GetMapping("/pending-users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List users pending admin approval (Admin only)")
    public ResponseEntity<ApiResponse<List<UserDtos.UserResponse>>> pendingUsers() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getPendingApproval()));
    }

    /**
     * POST /api/v1/auth/approve/{userId}
     * Activates an inactive (pending) user account.
     * Only accessible by ADMIN.
     */
    @PostMapping("/approve/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approve a pending user registration (Admin only)")
    public ResponseEntity<ApiResponse<UserDtos.UserResponse>> approveUser(
            @PathVariable String userId,
            @AuthenticationPrincipal UserDetailsImpl admin) {
        return ResponseEntity.ok(ApiResponse.ok(
                userService.approveUser(userId, admin.getId())
        ));
    }

    /**
     * POST /api/v1/auth/reject/{userId}
     * Permanently deletes a pending user account that should not be approved.
     * Only accessible by ADMIN.
     */
    @DeleteMapping("/reject/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reject and delete a pending user registration (Admin only)")
    public ResponseEntity<ApiResponse<Void>> rejectUser(
            @PathVariable String userId,
            @AuthenticationPrincipal UserDetailsImpl admin) {
        userService.rejectUser(userId, admin.getId());
        return ResponseEntity.ok(ApiResponse.ok("User registration rejected and removed"));
    }
}








//package com.pixelforge.nexus.controller;
//
//import com.pixelforge.nexus.dto.ApiResponse;
//import com.pixelforge.nexus.dto.AuthDtos;
//import com.pixelforge.nexus.security.UserDetailsImpl;
//import com.pixelforge.nexus.service.AuthService;
//import dev.samstevens.totp.exceptions.QrGenerationException;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import jakarta.validation.Valid;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.security.core.annotation.AuthenticationPrincipal;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/api/v1/auth")
//@RequiredArgsConstructor
//@Tag(name = "Authentication", description = "Login, MFA and password management")
//public class AuthController {
//
//    private final AuthService authService;
//
//    @PostMapping("/login")
//    @Operation(summary = "Authenticate with email + password")
//    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> login(
//            @Valid @RequestBody AuthDtos.LoginRequest req) {
//        return ResponseEntity.ok(ApiResponse.ok(authService.login(req)));
//    }
//
//    @PostMapping("/mfa-verify")
//    @Operation(summary = "Complete login with TOTP code")
//    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> mfaVerify(
//            @Valid @RequestBody AuthDtos.MfaVerifyRequest req) {
//        return ResponseEntity.ok(ApiResponse.ok(authService.verifyMfa(req)));
//    }
//
//    @GetMapping("/me")
//    @PreAuthorize("isAuthenticated()")
//    @Operation(summary = "Get current authenticated user info")
//    public ResponseEntity<ApiResponse<?>> me(@AuthenticationPrincipal UserDetailsImpl user) {
//        return ResponseEntity.ok(ApiResponse.ok(
//            java.util.Map.of(
//                "id", user.getId(),
//                "email", user.getEmail(),
//                "role", user.getRole().name(),
//                "mfaEnabled", user.isMfaEnabled()
//            )
//        ));
//    }
//
//    @PostMapping("/mfa/setup")
//    @PreAuthorize("isAuthenticated()")
//    @Operation(summary = "Generate MFA secret and QR code")
//    public ResponseEntity<ApiResponse<AuthDtos.MfaSetupResponse>> mfaSetup(
//            @AuthenticationPrincipal UserDetailsImpl user) throws QrGenerationException {
//        return ResponseEntity.ok(ApiResponse.ok(authService.setupMfa(user.getId())));
//    }
//
//    @PostMapping("/mfa/enable")
//    @PreAuthorize("isAuthenticated()")
//    @Operation(summary = "Confirm and activate MFA with a valid TOTP code")
//    public ResponseEntity<ApiResponse<Void>> mfaEnable(
//            @AuthenticationPrincipal UserDetailsImpl user,
//            @Valid @RequestBody AuthDtos.MfaEnableRequest req) {
//        authService.enableMfa(user.getId(), req);
//        return ResponseEntity.ok(ApiResponse.ok("MFA enabled successfully"));
//    }
//
//    @PostMapping("/mfa/disable")
//    @PreAuthorize("isAuthenticated()")
//    @Operation(summary = "Disable MFA for the current user")
//    public ResponseEntity<ApiResponse<Void>> mfaDisable(
//            @AuthenticationPrincipal UserDetailsImpl user) {
//        authService.disableMfa(user.getId());
//        return ResponseEntity.ok(ApiResponse.ok("MFA disabled"));
//    }
//
//    @PostMapping("/change-password")
//    @PreAuthorize("isAuthenticated()")
//    @Operation(summary = "Change the authenticated user's password")
//    public ResponseEntity<ApiResponse<Void>> changePassword(
//            @AuthenticationPrincipal UserDetailsImpl user,
//            @Valid @RequestBody AuthDtos.ChangePasswordRequest req) {
//        authService.changePassword(user.getId(), req);
//        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
//    }
//}
