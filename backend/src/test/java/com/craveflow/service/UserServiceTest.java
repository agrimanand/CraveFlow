package com.craveflow.service;

import com.craveflow.dto.UpdateUserProfileRequest;
import com.craveflow.dto.UserProfileResponseDto;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.UserMapper;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserProfileResponseDto testProfileDto;
    private final String TEST_EMAIL = "test@example.com";

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .name("Test User")
                .email(TEST_EMAIL)
                .phone("1234567890")
                .passwordHash("hash")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build();
        testUser.setId(UUID.randomUUID());

        testProfileDto = new UserProfileResponseDto(
                testUser.getId(),
                testUser.getName(),
                testUser.getEmail(),
                testUser.getPhone(),
                "CUSTOMER",
                null
        );
    }

    @Nested
    @DisplayName("Get User Profile Tests")
    class GetUserProfileTests {

        @Test
        @DisplayName("Should successfully retrieve user profile")
        void shouldGetUserProfile() {
            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(testUser));
            when(userMapper.toUserProfileResponseDto(testUser)).thenReturn(testProfileDto);

            UserProfileResponseDto result = userService.getUserProfile(TEST_EMAIL);

            assertNotNull(result);
            assertEquals(testProfileDto.id(), result.id());
            assertEquals(testProfileDto.email(), result.email());
            verify(userRepository).findByEmail(TEST_EMAIL);
            verify(userMapper).toUserProfileResponseDto(testUser);
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when user does not exist")
        void shouldThrowExceptionWhenUserNotFound() {
            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> userService.getUserProfile(TEST_EMAIL));
            verify(userRepository).findByEmail(TEST_EMAIL);
            verifyNoInteractions(userMapper);
        }
    }

    @Nested
    @DisplayName("Update User Profile Tests")
    class UpdateUserProfileTests {

        @Test
        @DisplayName("Should successfully update user profile")
        void shouldUpdateUserProfile() {
            UpdateUserProfileRequest request = new UpdateUserProfileRequest("Updated Name", "0987654321", "image.png");

            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByPhone(request.phone())).thenReturn(false);
            when(userRepository.save(any(User.class))).thenReturn(testUser);
            
            UserProfileResponseDto updatedDto = new UserProfileResponseDto(
                    testUser.getId(),
                    "Updated Name",
                    testUser.getEmail(),
                    "0987654321",
                    "CUSTOMER",
                    "image.png"
            );
            when(userMapper.toUserProfileResponseDto(testUser)).thenReturn(updatedDto);

            UserProfileResponseDto result = userService.updateUserProfile(TEST_EMAIL, request);

            assertNotNull(result);
            assertEquals("Updated Name", result.name());
            assertEquals("0987654321", result.phone());
            assertEquals("image.png", result.profileImage());
            
            verify(userRepository).save(testUser);
            assertEquals("Updated Name", testUser.getName());
            assertEquals("0987654321", testUser.getPhone());
            assertEquals("image.png", testUser.getProfileImage());
        }

        @Test
        @DisplayName("Should clear phone and profile image if provided as blank")
        void shouldClearFields() {
            UpdateUserProfileRequest request = new UpdateUserProfileRequest(null, "", "");

            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);
            
            UserProfileResponseDto updatedDto = new UserProfileResponseDto(
                    testUser.getId(),
                    testUser.getName(),
                    testUser.getEmail(),
                    null,
                    "CUSTOMER",
                    null
            );
            when(userMapper.toUserProfileResponseDto(testUser)).thenReturn(updatedDto);

            UserProfileResponseDto result = userService.updateUserProfile(TEST_EMAIL, request);

            assertNotNull(result);
            assertNull(result.phone());
            assertNull(result.profileImage());
            
            verify(userRepository).save(testUser);
            assertNull(testUser.getPhone());
            assertNull(testUser.getProfileImage());
        }

        @Test
        @DisplayName("Should throw BadRequestException if phone is already used")
        void shouldThrowExceptionIfPhoneUsed() {
            UpdateUserProfileRequest request = new UpdateUserProfileRequest("Updated Name", "0987654321", null);

            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(testUser));
            when(userRepository.existsByPhone(request.phone())).thenReturn(true);

            assertThrows(BadRequestException.class, () -> userService.updateUserProfile(TEST_EMAIL, request));
            
            verify(userRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("Should skip phone check if phone is not changed")
        void shouldSkipPhoneCheckIfNotChanged() {
            UpdateUserProfileRequest request = new UpdateUserProfileRequest("Updated Name", "1234567890", null);

            when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);
            
            UserProfileResponseDto updatedDto = new UserProfileResponseDto(
                    testUser.getId(),
                    "Updated Name",
                    testUser.getEmail(),
                    "1234567890",
                    "CUSTOMER",
                    null
            );
            when(userMapper.toUserProfileResponseDto(testUser)).thenReturn(updatedDto);

            UserProfileResponseDto result = userService.updateUserProfile(TEST_EMAIL, request);

            assertNotNull(result);
            verify(userRepository, never()).existsByPhone(anyString());
            verify(userRepository).save(testUser);
        }
    }
}
