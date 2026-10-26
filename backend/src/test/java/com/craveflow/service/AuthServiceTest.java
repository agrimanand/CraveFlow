package com.craveflow.service;

import com.craveflow.dto.AuthRequest;
import com.craveflow.dto.AuthResponse;
import com.craveflow.dto.RegisterRequest;
import com.craveflow.exception.BadRequestException;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Should successfully register a new user and generate valid auth tokens")
    void shouldRegisterNewUser() {
        RegisterRequest request = new RegisterRequest(
                "John Doe",
                "johndoe@example.com",
                "Password123!",
                "9876543210"
        );

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertNotNull(response.userId());
        assertEquals("John Doe", response.name());
        assertEquals("johndoe@example.com", response.email());
        assertEquals("CUSTOMER", response.role());
        assertNotNull(response.accessToken());
        assertNotNull(response.refreshToken());

        assertTrue(userRepository.existsByEmail("johndoe@example.com"));
    }

    @Test
    @DisplayName("Should reject registration with duplicate email")
    void shouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "John Doe",
                "duplicate@example.com",
                "Password123!",
                null
        );

        authService.register(request);

        assertThrows(BadRequestException.class, () -> authService.register(request));
    }

    @Test
    @DisplayName("Should login registered user successfully")
    void shouldLoginSuccessfully() {
        RegisterRequest registerReq = new RegisterRequest(
                "Jane Doe",
                "janedoe@example.com",
                "Password123!",
                null
        );
        authService.register(registerReq);

        AuthRequest loginReq = new AuthRequest("janedoe@example.com", "Password123!");
        AuthResponse loginRes = authService.login(loginReq);

        assertNotNull(loginRes);
        assertEquals("janedoe@example.com", loginRes.email());
        assertNotNull(loginRes.accessToken());
    }
}
