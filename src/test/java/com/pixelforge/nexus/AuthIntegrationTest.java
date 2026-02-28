package com.pixelforge.nexus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pixelforge.nexus.dto.AuthDtos;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthIntegrationTest {

    @Autowired MockMvc          mockMvc;
    @Autowired ObjectMapper     mapper;
    @Autowired UserRepository   userRepository;
    @Autowired PasswordEncoder  passwordEncoder;

    private static final String EMAIL    = "test.admin@pixelforge.com";
    private static final String PASSWORD = "Admin@Secure1!";

    @BeforeEach
    void setup() {
        userRepository.deleteAll();
        var user = new User();
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setFirstName("Test");
        user.setLastName("Admin");
        user.setRole(User.Role.ADMIN);
        user.setActive(true);
        userRepository.save(user);
    }

    @Test @Order(1)
    @DisplayName("Valid credentials → JWT token returned")
    void loginSuccess() throws Exception {
        var req = new AuthDtos.LoginRequest();
        req.setEmail(EMAIL);
        req.setPassword(PASSWORD);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.token").isNotEmpty())
            .andExpect(jsonPath("$.data.role").value("ADMIN"))
            .andExpect(jsonPath("$.data.mfaRequired").value(false));
    }

    @Test @Order(2)
    @DisplayName("Wrong password → 401 Unauthorized")
    void loginFailWrongPassword() throws Exception {
        var req = new AuthDtos.LoginRequest();
        req.setEmail(EMAIL);
        req.setPassword("WrongPass@1");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test @Order(3)
    @DisplayName("Missing email field → 400 Bad Request")
    void loginValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"Admin@Secure1!\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test @Order(4)
    @DisplayName("Protected endpoint without token → 401")
    void protectedEndpointNoToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test @Order(5)
    @DisplayName("Admin endpoint with developer token → 403 Forbidden")
    void adminEndpointWithDevRole() throws Exception {
        // Create developer
        var dev = new User();
        dev.setEmail("dev@test.com");
        dev.setPassword(passwordEncoder.encode("Dev@Secure1!"));
        dev.setFirstName("Dev");
        dev.setLastName("User");
        dev.setRole(User.Role.DEVELOPER);
        dev.setActive(true);
        userRepository.save(dev);

        // Login as developer
        var loginReq = new AuthDtos.LoginRequest();
        loginReq.setEmail("dev@test.com");
        loginReq.setPassword("Dev@Secure1!");

        var result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(loginReq)))
            .andReturn().getResponse().getContentAsString();

        String token = mapper.readTree(result).at("/data/token").asText();

        // Access admin endpoint
        mockMvc.perform(get("/api/v1/admin/users")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());
    }

    @Test @Order(6)
    @DisplayName("Inactive account → 401")
    void loginInactiveAccount() throws Exception {
        var inactive = userRepository.findByEmail(EMAIL).orElseThrow();
        inactive.setActive(false);
        userRepository.save(inactive);

        var req = new AuthDtos.LoginRequest();
        req.setEmail(EMAIL);
        req.setPassword(PASSWORD);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());
    }
}
