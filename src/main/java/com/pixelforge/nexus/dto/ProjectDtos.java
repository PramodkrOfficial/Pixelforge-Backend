package com.pixelforge.nexus.dto;

import com.pixelforge.nexus.model.Project;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {}

    @Data
    public static class CreateProjectRequest {
        @NotBlank @Size(max = 120)
        private String name;

        @NotBlank @Size(max = 2000)
        private String description;

        @NotNull @Future
        private LocalDate deadline;

        private String leadId;   // optional at creation
    }

    @Data
    public static class UpdateProjectRequest {
        @Size(max = 120)   private String name;
        @Size(max = 2000)  private String description;
        private LocalDate deadline;
        private String leadId;
    }

    @Data
    public static class AssignMemberRequest {
        @NotNull private String memberId;
    }

    @Data
    public static class ProjectResponse {
        private String id;
        private String name;
        private String description;
        private LocalDate deadline;
        private Project.Status status;
        private String leadId;
        private String leadName;
        private List<UserDtos.UserResponse> members;
        private long documentCount;
        private Instant createdAt;
    }
}
