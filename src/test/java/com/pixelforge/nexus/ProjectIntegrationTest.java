package com.pixelforge.nexus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pixelforge.nexus.dto.AuthDtos;
import com.pixelforge.nexus.dto.ProjectDtos;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.ProjectRepository;
import com.pixelforge.nexus.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProjectIntegrationTest {

    @Autowired MockMvc          mockMvc;
    @Autowired ObjectMapper     mapper;
    @Autowired UserRepository   userRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired PasswordEncoder  passwordEncoder;

    private String adminToken;
    private String devToken;
    private String createdProjectId;

    @BeforeEach
    void setup() throws Exception {
        userRepository.deleteAll();
        projectRepository.deleteAll();

        // Admin
        createUser("admin@test.com", "Admin@Test1!", User.Role.ADMIN);
        adminToken = login("admin@test.com", "Admin@Test1!");

        // Developer
        createUser("dev@test.com", "Dev@Test1!", User.Role.DEVELOPER);
        devToken = login("dev@test.com", "Dev@Test1!");
    }

    @Test @Order(1)
    @DisplayName("Admin can create a project")
    void adminCreatesProject() throws Exception {
        var req = new ProjectDtos.CreateProjectRequest();
        req.setName("Galaxy Warriors");
        req.setDescription("An epic space RPG");
        req.setDeadline(LocalDate.now().plusMonths(6));

        var result = mockMvc.perform(post("/api/v1/projects")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Galaxy Warriors"))
            .andReturn();

        createdProjectId = mapper.readTree(
                result.getResponse().getContentAsString()).at("/data/id").asText();
    }

    @Test @Order(2)
    @DisplayName("Developer cannot create a project → 403")
    void devCannotCreateProject() throws Exception {
        var req = new ProjectDtos.CreateProjectRequest();
        req.setName("Hacked Project");
        req.setDescription("...");
        req.setDeadline(LocalDate.now().plusMonths(1));

        mockMvc.perform(post("/api/v1/projects")
                .header("Authorization", "Bearer " + devToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isForbidden());
    }

    @Test @Order(3)
    @DisplayName("Developer cannot access unassigned project → 403")
    void devCannotAccessUnassignedProject() throws Exception {
        // Admin creates project
        var req = new ProjectDtos.CreateProjectRequest();
        req.setName("Secret Project");
        req.setDescription("Not for dev");
        req.setDeadline(LocalDate.now().plusMonths(3));

        var result = mockMvc.perform(post("/api/v1/projects")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andReturn();

        String projectId = mapper.readTree(
                result.getResponse().getContentAsString()).at("/data/id").asText();

        // Dev tries to access it
        mockMvc.perform(get("/api/v1/projects/" + projectId)
                .header("Authorization", "Bearer " + devToken))
            .andExpect(status().isForbidden());
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private void createUser(String email, String password, User.Role role) {
        var u = new User();
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(password));
        u.setFirstName("Test");
        u.setLastName(role.name());
        u.setRole(role);
        u.setActive(true);
        userRepository.save(u);
    }

    private String login(String email, String password) throws Exception {
        var req = new AuthDtos.LoginRequest();
        req.setEmail(email);
        req.setPassword(password);
        var response = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).at("/data/token").asText();
    }
}
