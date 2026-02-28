package com.pixelforge.nexus.service;

import com.pixelforge.nexus.dto.AuthDtos;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.UserRepository;
import com.pixelforge.nexus.security.UserDetailsImpl;
import com.pixelforge.nexus.security.jwt.JwtUtils;
import com.pixelforge.nexus.security.mfa.TotpService;
import dev.samstevens.totp.exceptions.QrGenerationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAILURES = 20;
    private static final int LOCK_MINUTES = 1;

    private final AuthenticationManager authManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final TotpService totpService;
    private final AuditService auditService;


    @Value("${app.signup.require-approval:false}")
    private boolean requireApproval;


    @Value("${app.signup.enabled:true}")
    private boolean signupEnabled;

    // ── Self-Registration ──────────────────────────────────────────────────
    public AuthDtos.SignupResponse signup(AuthDtos.SignupRequest req) {
        if (!signupEnabled) {
            throw new IllegalStateException("Self-registration is currently disabled. Contact an administrator.");
        }

        // Validate passwords match
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        // Check email uniqueness
        if (userRepository.existsByEmail(req.getEmail().toLowerCase().trim())) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        // Build user — public signup always gets DEVELOPER role for security
        // (Admins use /api/v1/admin/users to create privileged accounts)
        var user = new User();
        user.setEmail(req.getEmail().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFirstName(req.getFirstName().trim());
        user.setLastName(req.getLastName().trim());
        user.setRole(User.Role.DEVELOPER);   // locked to DEVELOPER for self-signup
        user.setActive(!requireApproval);    // inactive if approval required
        user.setMfaEnabled(false);

        User saved = userRepository.save(user);

        auditService.log(
                saved.getId(),
                saved.getEmail(),
                "USER_SELF_REGISTERED",
                "AUTH",
                saved.getId(),
                requireApproval
                        ? "Self-registration; pending admin approval"
                        : "Self-registration; account immediately active"
        );

        log.info("New self-registered user: {} (active={})", saved.getEmail(), saved.isActive());
        return AuthDtos.SignupResponse.of(saved, requireApproval);
    }

    // ── Login ──────────────────────────────────────────────────────────────
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!user.isActive()) {
            // Give a clear message distinguishing pending-approval from disabled
            if (requireApproval) {
                throw new IllegalStateException("Your account is pending administrator approval.");
            }
            throw new IllegalStateException("Account is deactivated. Contact your administrator.");
        }
        if (user.isLocked()) throw new IllegalStateException("Account temporarily locked. Try again later.");

        Authentication auth;
        try {
            auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword())
            );
        } catch (Exception e) {
            handleFailedLogin(user);
            throw new IllegalArgumentException("Invalid email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        SecurityContextHolder.getContext().setAuthentication(auth);
        UserDetailsImpl principal = (UserDetailsImpl) auth.getPrincipal();

        if (principal.isMfaEnabled()) {
            auditService.log(user.getId(), user.getEmail(), "LOGIN_MFA_REQUIRED",
                    "AUTH", null, "Credentials OK, MFA required");
            return AuthDtos.LoginResponse.mfaRequired(req.getEmail());
        }

        String token = jwtUtils.generateToken(user.getEmail());
        auditService.log(user.getId(), user.getEmail(), "LOGIN_SUCCESS",
                "AUTH", null, "Successful login");
        return AuthDtos.LoginResponse.authenticated(token, user.getId(), user.getEmail(), user.getRole());
    }

    // ── MFA Verify ────────────────────────────────────────────────────────
    public AuthDtos.LoginResponse verifyMfa(AuthDtos.MfaVerifyRequest req) {
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!user.isMfaEnabled() || user.getMfaSecret() == null) {
            throw new IllegalStateException("MFA is not configured for this account");
        }
        if (!totpService.verifyCode(user.getMfaSecret(), req.getTotpCode())) {
            throw new IllegalArgumentException("Invalid or expired MFA code");
        }

        String token = jwtUtils.generateToken(user.getEmail());
        auditService.log(user.getId(), user.getEmail(), "LOGIN_MFA_SUCCESS",
                "AUTH", null, "MFA verified, login complete");
        return AuthDtos.LoginResponse.authenticated(token, user.getId(), user.getEmail(), user.getRole());
    }

    // ── MFA Setup ─────────────────────────────────────────────────────────
    public AuthDtos.MfaSetupResponse setupMfa(String userId) throws QrGenerationException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String secret = totpService.generateSecret();
        user.setMfaSecret(secret);
        userRepository.save(user);

        var response = new AuthDtos.MfaSetupResponse();
        response.setSecret(secret);
        response.setQrDataUri(totpService.getQrDataUri(user.getEmail(), secret));
        return response;
    }

    public void enableMfa(String userId, AuthDtos.MfaEnableRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getMfaSecret() == null)
            throw new IllegalStateException("MFA not set up. Call /api/v1/auth/mfa/setup first.");
        if (!totpService.verifyCode(user.getMfaSecret(), req.getTotpCode()))
            throw new IllegalArgumentException("Invalid TOTP code — MFA not enabled");

        user.setMfaEnabled(true);
        userRepository.save(user);
        auditService.log(userId, user.getEmail(), "MFA_ENABLED", "USER", userId, "MFA activated");
    }

    public void disableMfa(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        userRepository.save(user);
        auditService.log(userId, user.getEmail(), "MFA_DISABLED", "USER", userId, "MFA deactivated");
    }

    // ── Change Password ───────────────────────────────────────────────────
    public void changePassword(String userId, AuthDtos.ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword()))
            throw new IllegalArgumentException("Current password is incorrect");

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        auditService.log(userId, user.getEmail(), "PASSWORD_CHANGED", "USER", userId, "Password updated");
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private void handleFailedLogin(User user) {
        int failures = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(failures);
        if (failures >= MAX_FAILURES) {
            user.setLockedUntil(Instant.now().plusSeconds(LOCK_MINUTES * 60L));
            log.warn("Account locked for {} minutes: {}", LOCK_MINUTES, user.getEmail());
        }
        userRepository.save(user);
    }
}








//package com.pixelforge.nexus.service;
//
//import com.pixelforge.nexus.dto.AuthDtos;
//import com.pixelforge.nexus.model.User;
//import com.pixelforge.nexus.repository.UserRepository;
//import com.pixelforge.nexus.security.UserDetailsImpl;
//import com.pixelforge.nexus.security.jwt.JwtUtils;
//import com.pixelforge.nexus.security.mfa.TotpService;
//import dev.samstevens.totp.exceptions.QrGenerationException;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import java.time.Instant;
//
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class AuthService {
//
//    private static final int MAX_FAILURES = 5;
//    private static final int LOCK_MINUTES = 15;
//
//    private final AuthenticationManager authManager;
//    private final UserRepository userRepository;
//    private final PasswordEncoder passwordEncoder;
//    private final JwtUtils jwtUtils;
//    private final TotpService totpService;
//    private final AuditService auditService;
//
//    // ── Login ──────────────────────────────────────────────────────────────
//    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest req) {
//        User user = userRepository.findByEmail(req.getEmail())
//                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
//
//        if (!user.isActive()) throw new IllegalStateException("Account is deactivated");
//        if (user.isLocked()) throw new IllegalStateException("Account temporarily locked. Try again later.");
//
//        // Delegate credential check to Spring Security
//        Authentication auth;
//        try {
//            auth = authManager.authenticate(
//                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword())
//            );
//        } catch (Exception e) {
//            handleFailedLogin(user);
//            throw new IllegalArgumentException("Invalid email or password");
//        }
//
//        // Reset failure counter on success
//        user.setFailedLoginAttempts(0);
//        user.setLockedUntil(null);
//        userRepository.save(user);
//
//        SecurityContextHolder.getContext().setAuthentication(auth);
//        UserDetailsImpl principal = (UserDetailsImpl) auth.getPrincipal();
//
//        // If MFA enabled, don't issue token yet
//        if (principal.isMfaEnabled()) {
//            auditService.log(user.getId(), user.getEmail(), "LOGIN_MFA_REQUIRED",
//                             "AUTH", null, "Credentials OK, MFA required");
//            return AuthDtos.LoginResponse.mfaRequired(req.getEmail());
//        }
//
//        String token = jwtUtils.generateToken(user.getEmail());
//        auditService.log(user.getId(), user.getEmail(), "LOGIN_SUCCESS",
//                         "AUTH", null, "Successful login");
//        return AuthDtos.LoginResponse.authenticated(token, user.getId(), user.getEmail(), user.getRole());
//    }
//
//    // ── MFA Verify ────────────────────────────────────────────────────────
//    public AuthDtos.LoginResponse verifyMfa(AuthDtos.MfaVerifyRequest req) {
//        User user = userRepository.findByEmail(req.getEmail())
//                .orElseThrow(() -> new IllegalArgumentException("User not found"));
//
//        if (!user.isMfaEnabled() || user.getMfaSecret() == null) {
//            throw new IllegalStateException("MFA is not configured for this account");
//        }
//        if (!totpService.verifyCode(user.getMfaSecret(), req.getTotpCode())) {
//            throw new IllegalArgumentException("Invalid or expired MFA code");
//        }
//
//        String token = jwtUtils.generateToken(user.getEmail());
//        auditService.log(user.getId(), user.getEmail(), "LOGIN_MFA_SUCCESS",
//                         "AUTH", null, "MFA verified, login complete");
//        return AuthDtos.LoginResponse.authenticated(token, user.getId(), user.getEmail(), user.getRole());
//    }
//
//    // ── MFA Setup ─────────────────────────────────────────────────────────
//    public AuthDtos.MfaSetupResponse setupMfa(String userId) throws QrGenerationException {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new IllegalArgumentException("User not found"));
//
//        String secret = totpService.generateSecret();
//        user.setMfaSecret(secret);           // Store pending secret
//        userRepository.save(user);
//
//        var response = new AuthDtos.MfaSetupResponse();
//        response.setSecret(secret);
//        response.setQrDataUri(totpService.getQrDataUri(user.getEmail(), secret));
//        return response;
//    }
//
//    public void enableMfa(String userId, AuthDtos.MfaEnableRequest req) {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new IllegalArgumentException("User not found"));
//
//        if (user.getMfaSecret() == null)
//            throw new IllegalStateException("MFA not set up. Call /api/v1/auth/mfa/setup first.");
//        if (!totpService.verifyCode(user.getMfaSecret(), req.getTotpCode()))
//            throw new IllegalArgumentException("Invalid TOTP code — MFA not enabled");
//
//        user.setMfaEnabled(true);
//        userRepository.save(user);
//        auditService.log(userId, user.getEmail(), "MFA_ENABLED", "USER", userId, "MFA activated");
//    }
//
//    public void disableMfa(String userId) {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new IllegalArgumentException("User not found"));
//        user.setMfaEnabled(false);
//        user.setMfaSecret(null);
//        userRepository.save(user);
//        auditService.log(userId, user.getEmail(), "MFA_DISABLED", "USER", userId, "MFA deactivated");
//    }
//
//    // ── Change Password ───────────────────────────────────────────────────
//    public void changePassword(String userId, AuthDtos.ChangePasswordRequest req) {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new IllegalArgumentException("User not found"));
//
//        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword()))
//            throw new IllegalArgumentException("Current password is incorrect");
//
//        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
//        userRepository.save(user);
//        auditService.log(userId, user.getEmail(), "PASSWORD_CHANGED", "USER", userId, "Password updated");
//    }
//
//    // ── Helpers ───────────────────────────────────────────────────────────
//    private void handleFailedLogin(User user) {
//        int failures = user.getFailedLoginAttempts() + 1;
//        user.setFailedLoginAttempts(failures);
//        if (failures >= MAX_FAILURES) {
//            user.setLockedUntil(Instant.now().plusSeconds(LOCK_MINUTES * 60L));
//            log.warn("Account locked for {} minutes: {}", LOCK_MINUTES, user.getEmail());
//        }
//        userRepository.save(user);
//    }
//}
