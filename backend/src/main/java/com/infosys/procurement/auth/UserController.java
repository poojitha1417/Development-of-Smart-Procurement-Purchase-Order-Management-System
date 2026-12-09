package com.infosys.procurement.auth;

import com.infosys.procurement.audit.AuditLogService;
import com.infosys.procurement.auth.dto.UserResponse;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private AuditLogService auditLogService;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    public record CreateUserRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank @Size(max = 150) String name,
        @NotNull Role role,
        @Size(max = 100) String department
    ) {}

    public record UpdateUserAccessRequest(
        @NotNull Role role,
        @Size(max = 100) String department
    ) {}

    @GetMapping
    public List<UserResponse> list() {
        return userRepository.findAll().stream()
            .map(UserResponse::fromEntity)
            .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@jakarta.validation.Valid @RequestBody CreateUserRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with email " + cleanEmail + " already exists.");
        }
        User user = new User(
            cleanEmail,
            passwordEncoder.encode(request.password()),
            request.name().trim(),
            request.role(),
            true
        );
        if (request.department() != null && !request.department().isBlank()) {
            user.setDepartment(request.department().trim());
        }
        User saved = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record("USER_ACCESS", "CREATED_USER", "User", saved.getEmail(),
                "Provisioned user " + saved.getName() + " with role " + saved.getRole());
        }
        return UserResponse.fromEntity(saved);
    }

    @PatchMapping("/{id}/access")
    public UserResponse updateAccess(@PathVariable Long id,
                                     @jakarta.validation.Valid @RequestBody UpdateUserAccessRequest request) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Role prevRole = user.getRole();
        user.setRole(request.role());
        user.setDepartment(request.department() != null && !request.department().isBlank()
            ? request.department().trim() : null);
        User saved = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record("USER_ACCESS", "UPDATED_ROLE", "User", saved.getEmail(),
                "Updated access for " + saved.getName() + ": " + prevRole + " -> " + saved.getRole());
        }
        return UserResponse.fromEntity(saved);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Boolean active = body.get("active");
        if (active == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'active' is required");
        }
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        SecurityUtils.getAuthenticatedUser().ifPresent(current -> {
            if (current.getId().equals(user.getId()) && !active) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own active session.");
            }
        });

        user.setActive(active);
        User saved = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record("USER_ACCESS", active ? "ACTIVATED_USER" : "DEACTIVATED_USER", "User", saved.getEmail(),
                (active ? "Activated" : "Deactivated") + " user account " + saved.getEmail());
        }
        return UserResponse.fromEntity(saved);
    }
}
