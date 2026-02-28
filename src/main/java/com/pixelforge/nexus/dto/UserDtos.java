package com.pixelforge.nexus.dto;

import com.pixelforge.nexus.model.User;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.Instant;

public final class UserDtos {

    private UserDtos() {}

    @Data
    public static class CreateUserRequest {
        @NotBlank @Email
        private String email;

        @NotBlank @Size(min = 8, max = 128)
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).+$",
            message = "Password must contain uppercase, lowercase, digit and special character"
        )
        private String password;

        @NotBlank @Size(max = 50)
        private String firstName;

        @NotBlank @Size(max = 50)
        private String lastName;

        @NotNull
        private User.Role role;
    }

    @Data
    public static class UpdateUserRequest {
        @Size(max = 50) private String firstName;
        @Size(max = 50) private String lastName;
        private User.Role role;
        private Boolean active;
    }

    @Data
    public static class UserResponse {
        private String id;
        private String email;
        private String firstName;
        private String lastName;
        private User.Role role;
        private boolean mfaEnabled;
        private boolean active;
        private Instant createdAt;

        public static UserResponse from(User u) {
            var r = new UserResponse();
            r.id = u.getId();
            r.email = u.getEmail();
            r.firstName = u.getFirstName();
            r.lastName = u.getLastName();
            r.role = u.getRole();
            r.mfaEnabled = u.isMfaEnabled();
            r.active = u.isActive();
            r.createdAt = u.getCreatedAt();
            return r;
        }
    }
}
