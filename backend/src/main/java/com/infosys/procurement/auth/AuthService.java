package com.infosys.procurement.auth;

import com.infosys.procurement.audit.AuditLogService;
import com.infosys.procurement.auth.dto.AuthResponse;
import com.infosys.procurement.auth.dto.LoginRequest;
import com.infosys.procurement.auth.dto.RegisterRequest;
import com.infosys.procurement.auth.dto.UserResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private AuditLogService auditLogService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Autowired(required = false)
    public void setAuditLogService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with email " + cleanEmail + " already exists.");
        }

        Role assignedRole = request.role();
        if (assignedRole == null) {
            // First registered user automatically becomes an administrator
            assignedRole = userRepository.count() == 0 ? Role.ROLE_ADMIN : Role.ROLE_EMPLOYEE;
        }

        User user = new User(
            cleanEmail,
            passwordEncoder.encode(request.password()),
            request.name().trim(),
            assignedRole,
            true
        );

        User savedUser = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.recordForActor("AUTH", "USER_REGISTERED", "User", savedUser.getEmail(),
                savedUser.getEmail(), savedUser.getName(), savedUser.getRole().name(),
                "Registered new account with role " + savedUser.getRole());
        }
        String token = jwtService.generateToken(savedUser);
        return AuthResponse.of(token, jwtService.getExpirationTime(), UserResponse.fromEntity(savedUser));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is disabled. Please contact an administrator.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        if (auditLogService != null) {
            auditLogService.recordForActor("AUTH", "USER_LOGIN", "User", user.getEmail(),
                user.getEmail(), user.getName(), user.getRole().name(),
                "Authenticated successfully via JWT");
        }
        String token = jwtService.generateToken(user);
        return AuthResponse.of(token, jwtService.getExpirationTime(), UserResponse.fromEntity(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        User user = SecurityUtils.getAuthenticatedUser()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No authenticated user session found."));
        return UserResponse.fromEntity(user);
    }
}
