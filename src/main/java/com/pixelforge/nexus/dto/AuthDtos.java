package com.pixelforge.nexus.dto;

import com.pixelforge.nexus.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

public final class AuthDtos {

    private AuthDtos() {}

    // ── Requests ───────────────────────────────────────────────────────────

    @Data
    public static class LoginRequest {
        @NotBlank @Email
        private String email;
        @NotBlank
        private String password;
    }

    /**
     * Public self-registration request.
     * Default role assigned is DEVELOPER (pending admin approval if
     * app.signup.require-approval=true).
     */
    @Data
    public static class SignupRequest {
        @NotBlank(message = "First name is required")
        @Size(min = 2, max = 50, message = "First name must be 2-50 characters")
        private String firstName;

        @NotBlank(message = "Last name is required")
        @Size(min = 2, max = 50, message = "Last name must be 2-50 characters")
        private String lastName;

        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be 8-128 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).+$",
                message = "Password must contain uppercase, lowercase, digit and special character"
        )
        private String password;

        @NotBlank(message = "Password confirmation is required")
        private String confirmPassword;

        /**
         * Optional: registrants can request a specific role.
         * The backend will cap this to DEVELOPER unless the
         * request comes from an already-authenticated ADMIN.
         */
        private String requestedRole;
    }

    @Data
    public static class SignupResponse {
        private String id;
        private String email;
        private String firstName;
        private String lastName;
        private String role;
        private boolean active;
        private boolean pendingApproval;
        private String message;

        public static SignupResponse of(User u, boolean pending) {
            var r = new SignupResponse();
            r.id = u.getId();
            r.email = u.getEmail();
            r.firstName = u.getFirstName();
            r.lastName = u.getLastName();
            r.role = u.getRole().name();
            r.active = u.isActive();
            r.pendingApproval = pending;
            r.message = pending
                    ? "Account created. An administrator must approve it before you can log in."
                    : "Account created successfully. You can now log in.";
            return r;
        }
    }

    @Data
    public static class MfaVerifyRequest {
        @NotBlank @Email
        private String email;
        @NotBlank @Size(min = 6, max = 6)
        private String totpCode;
    }

    @Data
    public static class MfaEnableRequest {
        @NotBlank @Size(min = 6, max = 6)
        private String totpCode;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank
        private String currentPassword;

        @NotBlank
        @Size(min = 8, max = 128)
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).+$",
                message = "Password must contain uppercase, lowercase, digit and special character"
        )
        private String newPassword;
    }

    // ── Responses ──────────────────────────────────────────────────────────

    @Data
    public static class LoginResponse {
        private String token;
        private String id;
        private String email;
        private String role;
        private boolean mfaRequired;

        public static LoginResponse mfaRequired(String email) {
            var r = new LoginResponse();
            r.email = email;
            r.mfaRequired = true;
            return r;
        }

        public static LoginResponse authenticated(String token, String id, String email, User.Role role) {
            var r = new LoginResponse();
            r.token = token;
            r.id = id;
            r.email = email;
            r.role = role.name();
            r.mfaRequired = false;
            return r;
        }
    }

    @Data
    public static class MfaSetupResponse {
        private String secret;
        private String qrDataUri;
    }
}








//package com.pixelforge.nexus.dto;
//
//import com.pixelforge.nexus.model.User;
//import jakarta.validation.constraints.Email;
//import jakarta.validation.constraints.NotBlank;
//import jakarta.validation.constraints.Pattern;
//import jakarta.validation.constraints.Size;
//import lombok.Data;
//
//public final class AuthDtos {
//
//    private AuthDtos() {}
//
//    // ── Requests ───────────────────────────────────────────────────────────
//    @Data
//    public static class LoginRequest {
//        @NotBlank @Email
//        private String email;
//        @NotBlank
//        private String password;
//    }
//
//    @Data
//    public static class MfaVerifyRequest {
//        @NotBlank @Email
//        private String email;
//        @NotBlank @Size(min = 6, max = 6)
//        private String totpCode;
//    }
//
//    @Data
//    public static class MfaEnableRequest {
//        @NotBlank @Size(min = 6, max = 6)
//        private String totpCode;
//    }
//
//    @Data
//    public static class ChangePasswordRequest {
//        @NotBlank
//        private String currentPassword;
//
//        @NotBlank
//        @Size(min = 8, max = 128)
//        @Pattern(
//            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).+$",
//            message = "Password must contain uppercase, lowercase, digit and special character"
//        )
//        private String newPassword;
//    }
//
//    // ── Responses ──────────────────────────────────────────────────────────
//    @Data
//    public static class LoginResponse {
//        private String token;
//        private String id;
//        private String email;
//        private String role;
//        private boolean mfaRequired;
//
//        public static LoginResponse mfaRequired(String email) {
//            var r = new LoginResponse();
//            r.email = email;
//            r.mfaRequired = true;
//            return r;
//        }
//
//        public static LoginResponse authenticated(String token, String id, String email, User.Role role) {
//            var r = new LoginResponse();
//            r.token = token;
//            r.id = id;
//            r.email = email;
//            r.role = role.name();
//            r.mfaRequired = false;
//            return r;
//        }
//    }
//
//    @Data
//    public static class MfaSetupResponse {
//        private String secret;
//        private String qrDataUri;
//    }
//}
