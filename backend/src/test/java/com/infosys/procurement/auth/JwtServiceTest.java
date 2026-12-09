package com.infosys.procurement.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User testUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 3600000L); // 1 hour

        testUser = new User("sarah@procura.com", "hash", "Sarah Jenkins", Role.ROLE_EMPLOYEE, true);
        testUser.setEmail("sarah@procura.com");
    }

    @Test
    void generateAndValidateToken_Success() {
        String token = jwtService.generateToken(testUser);
        assertNotNull(token);
        assertFalse(token.isBlank());

        String extractedUsername = jwtService.extractUsername(token);
        assertEquals("sarah@procura.com", extractedUsername);

        boolean isValid = jwtService.isTokenValid(token, testUser);
        assertTrue(isValid);
    }

    @Test
    void isTokenValid_DifferentUser_ReturnsFalse() {
        String token = jwtService.generateToken(testUser);
        User differentUser = new User("other@procura.com", "hash", "Other User", Role.ROLE_APPROVER, true);

        boolean isValid = jwtService.isTokenValid(token, differentUser);
        assertFalse(isValid);
    }

    @Test
    void isTokenExpired_ExpiredToken_ThrowsExceptionOrReturnsExpired() {
        JwtService shortLivedJwtService = new JwtService();
        ReflectionTestUtils.setField(shortLivedJwtService, "secretKey", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(shortLivedJwtService, "jwtExpiration", -1000L); // Already expired

        String expiredToken = shortLivedJwtService.generateToken(testUser);

        assertThrows(Exception.class, () -> {
            shortLivedJwtService.isTokenValid(expiredToken, testUser);
        });
    }

    @Test
    void extractUsername_MalformedToken_ThrowsException() {
        assertThrows(Exception.class, () -> {
            jwtService.extractUsername("malformed.jwt.token");
        });
    }
}
