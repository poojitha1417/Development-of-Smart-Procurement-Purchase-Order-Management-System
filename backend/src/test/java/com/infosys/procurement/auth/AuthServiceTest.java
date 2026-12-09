package com.infosys.procurement.auth;

import com.infosys.procurement.auth.dto.AuthResponse;
import com.infosys.procurement.auth.dto.LoginRequest;
import com.infosys.procurement.auth.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User(
            "test@procura.com",
            "$2a$10$hashedPasswordValueForTesting12345",
            "Test Employee",
            Role.ROLE_EMPLOYEE,
            true
        );
    }

    @Test
    void register_Success() {
        RegisterRequest request = new RegisterRequest(
            "newuser@procura.com",
            "password123",
            "New User",
            Role.ROLE_EMPLOYEE
        );

        when(userRepository.existsByEmail("newuser@procura.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtService.generateToken(any(User.class))).thenReturn("mock-jwt-token-12345");
        when(jwtService.getExpirationTime()).thenReturn(86400000L);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mock-jwt-token-12345", response.token());
        assertEquals("Bearer", response.tokenType());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_DuplicateEmail_ThrowsConflict() {
        RegisterRequest request = new RegisterRequest(
            "test@procura.com",
            "password123",
            "Duplicate User",
            Role.ROLE_EMPLOYEE
        );

        when(userRepository.existsByEmail("test@procura.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            authService.register(request)
        );

        assertTrue(ex.getMessage().contains("already exists"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_FirstUserBecomesAdmin() {
        RegisterRequest request = new RegisterRequest(
            "admin@procura.com",
            "admin1234",
            "First Admin",
            null
        );

        when(userRepository.existsByEmail("admin@procura.com")).thenReturn(false);
        when(userRepository.count()).thenReturn(0L);
        when(passwordEncoder.encode("admin1234")).thenReturn("$2a$10$encodedAdminPassword");

        User adminUser = new User("admin@procura.com", "$2a$10$encodedAdminPassword", "First Admin", Role.ROLE_ADMIN, true);
        when(userRepository.save(any(User.class))).thenReturn(adminUser);
        when(jwtService.generateToken(any(User.class))).thenReturn("admin-token");
        when(jwtService.getExpirationTime()).thenReturn(86400000L);

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(Role.ROLE_ADMIN, response.user().role());
    }

    @Test
    void login_Success() {
        LoginRequest request = new LoginRequest("test@procura.com", "password123");

        when(userRepository.findByEmail("test@procura.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("password123", sampleUser.getPasswordHash())).thenReturn(true);
        when(jwtService.generateToken(sampleUser)).thenReturn("valid-login-jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(86400000L);

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("valid-login-jwt-token", response.token());
        assertEquals("test@procura.com", response.user().email());
    }

    @Test
    void login_WrongPassword_ThrowsUnauthorized() {
        LoginRequest request = new LoginRequest("test@procura.com", "wrongpassword");

        when(userRepository.findByEmail("test@procura.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrongpassword", sampleUser.getPasswordHash())).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            authService.login(request)
        );

        assertTrue(ex.getMessage().contains("Invalid email or password"));
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void login_NonExistentEmail_ThrowsUnauthorized() {
        LoginRequest request = new LoginRequest("nonexistent@procura.com", "password123");

        when(userRepository.findByEmail("nonexistent@procura.com")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () ->
            authService.login(request)
        );
    }

    @Test
    void login_DisabledAccount_ThrowsForbidden() {
        sampleUser.setActive(false);
        LoginRequest request = new LoginRequest("test@procura.com", "password123");

        when(userRepository.findByEmail("test@procura.com")).thenReturn(Optional.of(sampleUser));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            authService.login(request)
        );

        assertTrue(ex.getMessage().contains("Account is disabled"));
    }
}
