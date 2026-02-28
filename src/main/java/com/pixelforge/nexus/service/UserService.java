package com.pixelforge.nexus.service;

import com.pixelforge.nexus.dto.UserDtos;
import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    // ── Admin: Create User ────────────────────────────────────────────────

    public UserDtos.UserResponse createUser(UserDtos.CreateUserRequest req, String adminId) {
        if (userRepository.existsByEmail(req.getEmail().toLowerCase().trim())) {
            throw new IllegalArgumentException("Email already in use: " + req.getEmail());
        }

        var user = new User();
        user.setEmail(req.getEmail().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFirstName(req.getFirstName().trim());
        user.setLastName(req.getLastName().trim());
        user.setRole(req.getRole());
        user.setActive(true); // Admin-created accounts are immediately active

        User saved = userRepository.save(user);
        auditService.log(adminId, null, "USER_CREATED", "USER", saved.getId(),
                "Admin created user: " + saved.getEmail() + " role=" + saved.getRole());
        return UserDtos.UserResponse.from(saved);
    }

    // ── Admin: Read ───────────────────────────────────────────────────────

    public List<UserDtos.UserResponse> getAll() {
        return userRepository.findAll().stream()
                .map(UserDtos.UserResponse::from)
                .collect(Collectors.toList());
    }

    public UserDtos.UserResponse getById(String userId) {
        return userRepository.findById(userId)
                .map(UserDtos.UserResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
    }

    // ── Admin: Update ─────────────────────────────────────────────────────

    public UserDtos.UserResponse updateUser(String userId, UserDtos.UpdateUserRequest req, String adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (req.getFirstName() != null) user.setFirstName(req.getFirstName().trim());
        if (req.getLastName()  != null) user.setLastName(req.getLastName().trim());
        if (req.getRole()      != null) user.setRole(req.getRole());
        if (req.getActive()    != null) user.setActive(req.getActive());

        User saved = userRepository.save(user);
        auditService.log(adminId, null, "USER_UPDATED", "USER", saved.getId(),
                "Updated user: " + saved.getEmail());
        return UserDtos.UserResponse.from(saved);
    }

    // ── Signup Approval Workflow ──────────────────────────────────────────

    /**
     * Returns all users with active=false — these are self-registered
     * users awaiting admin approval.
     */
    public List<UserDtos.UserResponse> getPendingApproval() {
        return userRepository.findByActiveFalse().stream()
                .map(UserDtos.UserResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * Activates a pending user — called by an admin from the UI.
     */
    public UserDtos.UserResponse approveUser(String userId, String adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (user.isActive()) {
            throw new IllegalStateException("User is already active");
        }

        user.setActive(true);
        User saved = userRepository.save(user);

        auditService.log(adminId, null, "USER_APPROVED", "USER", saved.getId(),
                "Admin approved registration for: " + saved.getEmail());
        log.info("Admin {} approved user {}", adminId, saved.getEmail());
        return UserDtos.UserResponse.from(saved);
    }

    /**
     * Permanently deletes a pending (inactive) user that should not be approved.
     */
    public void rejectUser(String userId, String adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (user.isActive()) {
            throw new IllegalStateException("Cannot reject an already-active user. Use deactivate instead.");
        }

        String email = user.getEmail();
        userRepository.deleteById(userId);

        auditService.log(adminId, null, "USER_REJECTED", "USER", userId,
                "Admin rejected registration for: " + email);
        log.info("Admin {} rejected registration for {}", adminId, email);
    }
}









//package com.pixelforge.nexus.service;
//
//import com.pixelforge.nexus.dto.UserDtos;
//import com.pixelforge.nexus.model.User;
//import com.pixelforge.nexus.repository.UserRepository;
//import lombok.RequiredArgsConstructor;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class UserService {
//
//    private final UserRepository userRepository;
//    private final PasswordEncoder passwordEncoder;
//    private final AuditService auditService;
//
//    public UserDtos.UserResponse createUser(UserDtos.CreateUserRequest req, String adminId) {
//        if (userRepository.existsByEmail(req.getEmail()))
//            throw new IllegalArgumentException("Email already registered: " + req.getEmail());
//
//        var user = new User();
//        user.setEmail(req.getEmail());
//        user.setPassword(passwordEncoder.encode(req.getPassword()));
//        user.setFirstName(req.getFirstName());
//        user.setLastName(req.getLastName());
//        user.setRole(req.getRole());
//        user.setActive(true);
//
//        var saved = userRepository.save(user);
//        auditService.log(adminId, null, "USER_CREATED", "USER", saved.getId(),
//                "Created " + saved.getEmail() + " as " + saved.getRole());
//        return UserDtos.UserResponse.from(saved);
//    }
//
//    public UserDtos.UserResponse updateUser(String userId, UserDtos.UpdateUserRequest req, String adminId) {
//        var user = findById(userId);
//        if (req.getFirstName() != null) user.setFirstName(req.getFirstName());
//        if (req.getLastName()  != null) user.setLastName(req.getLastName());
//        if (req.getRole()      != null) user.setRole(req.getRole());
//        if (req.getActive()    != null) user.setActive(req.getActive());
//
//        var saved = userRepository.save(user);
//        auditService.log(adminId, null, "USER_UPDATED", "USER", userId, "Updated " + saved.getEmail());
//        return UserDtos.UserResponse.from(saved);
//    }
//
//    public List<UserDtos.UserResponse> getAll() {
//        return userRepository.findAll().stream()
//                .map(UserDtos.UserResponse::from).collect(Collectors.toList());
//    }
//
//    public UserDtos.UserResponse getById(String id) {
//        return UserDtos.UserResponse.from(findById(id));
//    }
//
//    public List<UserDtos.UserResponse> getByRole(User.Role role) {
//        return userRepository.findByRole(role).stream()
//                .map(UserDtos.UserResponse::from).collect(Collectors.toList());
//    }
//
//    // Returns raw entity (used by other services)
//    public User findById(String id) {
//        return userRepository.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
//    }
//
//    public User findByEmail(String email) {
//        return userRepository.findByEmail(email)
//                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
//    }
//}
