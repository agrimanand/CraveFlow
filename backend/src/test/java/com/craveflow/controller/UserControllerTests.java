package com.craveflow.controller;

import com.craveflow.dto.UpdateUserProfileRequest;
import com.craveflow.dto.UserProfileResponseDto;
import com.craveflow.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class UserControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    private final String TEST_EMAIL = "test@example.com";

    @Test
    @DisplayName("Should get user profile")
    @WithMockUser(username = TEST_EMAIL, roles = "CUSTOMER")
    void shouldGetUserProfile() throws Exception {
        UserProfileResponseDto responseDto = new UserProfileResponseDto(
                UUID.randomUUID(),
                "Test User",
                TEST_EMAIL,
                "1234567890",
                "CUSTOMER",
                null
        );

        when(userService.getUserProfile(TEST_EMAIL)).thenReturn(responseDto);

        mockMvc.perform(get("/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(TEST_EMAIL))
                .andExpect(jsonPath("$.name").value("Test User"));
    }

    @Test
    @DisplayName("Should update user profile")
    @WithMockUser(username = TEST_EMAIL, roles = "CUSTOMER")
    void shouldUpdateUserProfile() throws Exception {
        UpdateUserProfileRequest request = new UpdateUserProfileRequest(
                "Updated Name",
                "0987654321",
                "new_image.png"
        );

        UserProfileResponseDto responseDto = new UserProfileResponseDto(
                UUID.randomUUID(),
                "Updated Name",
                TEST_EMAIL,
                "0987654321",
                "CUSTOMER",
                "new_image.png"
        );

        when(userService.updateUserProfile(eq(TEST_EMAIL), any(UpdateUserProfileRequest.class)))
                .thenReturn(responseDto);

        mockMvc.perform(patch("/users/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.phone").value("0987654321"))
                .andExpect(jsonPath("$.profileImage").value("new_image.png"));
    }

    @Test
    @DisplayName("Should fail update if name is too short")
    @WithMockUser(username = TEST_EMAIL, roles = "CUSTOMER")
    void shouldFailUpdateIfValidationFails() throws Exception {
        UpdateUserProfileRequest request = new UpdateUserProfileRequest(
                "A", // Too short
                "0987654321",
                "new_image.png"
        );

        mockMvc.perform(patch("/users/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should forbid access for unauthenticated user")
    void shouldForbidUnauthenticatedUser() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isForbidden()); // or isUnauthorized depending on security config
    }
}
