package com.craveflow.service;

import com.craveflow.dto.DeliveryPartnerResponseDto;
import com.craveflow.dto.RegisterDeliveryPartnerRequest;
import com.craveflow.dto.UpdateDeliveryPartnerStatusRequest;
import com.craveflow.entity.DeliveryPartner;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.enums.VehicleType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.DeliveryPartnerMapper;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DeliveryPartnerServiceTest {

    @Mock
    private DeliveryPartnerRepository deliveryPartnerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DeliveryPartnerMapper deliveryPartnerMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DeliveryPartnerService deliveryPartnerService;

    private User testUser;
    private DeliveryPartner testPartner;
    private DeliveryPartnerResponseDto testResponseDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .name("Delivery Guy")
                .email("delivery@example.com")
                .phone("1112223333")
                .passwordHash("encoded")
                .role(Role.DELIVERY_PARTNER)
                .build();
        testUser.setId(UUID.randomUUID());

        testPartner = DeliveryPartner.builder()
                .user(testUser)
                .vehicleType(VehicleType.BIKE)
                .vehicleNumber("DL123")
                .isOnline(false)
                .isAvailable(false)
                .rating(BigDecimal.valueOf(4.5))
                .totalDeliveries(10)
                .build();
        testPartner.setId(UUID.randomUUID());

        testResponseDto = new DeliveryPartnerResponseDto(
                testPartner.getId(),
                testUser.getId(),
                testUser.getName(),
                testUser.getEmail(),
                testUser.getPhone(),
                testPartner.getVehicleType(),
                testPartner.getVehicleNumber(),
                testPartner.isOnline(),
                testPartner.isAvailable(),
                testPartner.getCurrentLatitude(),
                testPartner.getCurrentLongitude(),
                testPartner.getRating(),
                testPartner.getTotalDeliveries()
        );
    }

    @Nested
    @DisplayName("Register Delivery Partner Tests")
    class RegisterTests {

        @Test
        void shouldRegisterSuccessfully() {
            RegisterDeliveryPartnerRequest request = new RegisterDeliveryPartnerRequest(
                    "Delivery Guy", "delivery@example.com", "password123", "1112223333", VehicleType.BIKE, "DL123");

            when(userRepository.existsByEmail(request.email())).thenReturn(false);
            when(userRepository.existsByPhone(request.phone())).thenReturn(false);
            when(passwordEncoder.encode("password123")).thenReturn("encoded");
            when(userRepository.save(any(User.class))).thenReturn(testUser);
            when(deliveryPartnerRepository.save(any(DeliveryPartner.class))).thenReturn(testPartner);
            when(deliveryPartnerMapper.toResponseDto(testPartner)).thenReturn(testResponseDto);

            DeliveryPartnerResponseDto response = deliveryPartnerService.registerDeliveryPartner(request);

            assertNotNull(response);
            assertEquals("Delivery Guy", response.name());
            assertEquals(VehicleType.BIKE, response.vehicleType());
        }

        @Test
        void shouldThrowExceptionIfEmailExists() {
            RegisterDeliveryPartnerRequest request = new RegisterDeliveryPartnerRequest(
                    "Delivery Guy", "delivery@example.com", "password123", "1112223333", VehicleType.BIKE, "DL123");

            when(userRepository.existsByEmail(request.email())).thenReturn(true);

            assertThrows(BadRequestException.class, () -> deliveryPartnerService.registerDeliveryPartner(request));
        }

        @Test
        void shouldThrowExceptionIfPhoneExists() {
            RegisterDeliveryPartnerRequest request = new RegisterDeliveryPartnerRequest(
                    "Delivery Guy", "delivery@example.com", "password123", "1112223333", VehicleType.BIKE, "DL123");

            when(userRepository.existsByEmail(request.email())).thenReturn(false);
            when(userRepository.existsByPhone(request.phone())).thenReturn(true);

            assertThrows(BadRequestException.class, () -> deliveryPartnerService.registerDeliveryPartner(request));
        }
    }

    @Nested
    @DisplayName("Get Profile Tests")
    class GetProfileTests {

        @Test
        void shouldGetProfileSuccessfully() {
            when(userRepository.findByEmail("delivery@example.com")).thenReturn(Optional.of(testUser));
            when(deliveryPartnerRepository.findByUserId(testUser.getId())).thenReturn(Optional.of(testPartner));
            when(deliveryPartnerMapper.toResponseDto(testPartner)).thenReturn(testResponseDto);

            DeliveryPartnerResponseDto response = deliveryPartnerService.getMyProfile("delivery@example.com");

            assertNotNull(response);
            assertEquals("delivery@example.com", response.email());
        }

        @Test
        void shouldThrowExceptionIfUserNotFound() {
            when(userRepository.findByEmail("delivery@example.com")).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> deliveryPartnerService.getMyProfile("delivery@example.com"));
        }

        @Test
        void shouldThrowExceptionIfPartnerNotFound() {
            when(userRepository.findByEmail("delivery@example.com")).thenReturn(Optional.of(testUser));
            when(deliveryPartnerRepository.findByUserId(testUser.getId())).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> deliveryPartnerService.getMyProfile("delivery@example.com"));
        }
    }

    @Nested
    @DisplayName("Update Status Tests")
    class UpdateStatusTests {

        @Test
        void shouldUpdateStatusSuccessfully() {
            UpdateDeliveryPartnerStatusRequest request = new UpdateDeliveryPartnerStatusRequest(true, true, 12.34, 56.78);

            when(userRepository.findByEmail("delivery@example.com")).thenReturn(Optional.of(testUser));
            when(deliveryPartnerRepository.findByUserId(testUser.getId())).thenReturn(Optional.of(testPartner));
            when(deliveryPartnerRepository.save(any(DeliveryPartner.class))).thenReturn(testPartner);
            when(deliveryPartnerMapper.toResponseDto(testPartner)).thenReturn(testResponseDto);

            DeliveryPartnerResponseDto response = deliveryPartnerService.updateMyStatus("delivery@example.com", request);

            assertNotNull(response);
            assertTrue(testPartner.isOnline());
            assertTrue(testPartner.isAvailable());
            assertEquals(12.34, testPartner.getCurrentLatitude());
            assertEquals(56.78, testPartner.getCurrentLongitude());
            verify(deliveryPartnerRepository).save(testPartner);
        }

        @Test
        void shouldUpdatePartialStatusSuccessfully() {
            UpdateDeliveryPartnerStatusRequest request = new UpdateDeliveryPartnerStatusRequest(null, null, 12.34, null);

            when(userRepository.findByEmail("delivery@example.com")).thenReturn(Optional.of(testUser));
            when(deliveryPartnerRepository.findByUserId(testUser.getId())).thenReturn(Optional.of(testPartner));
            when(deliveryPartnerRepository.save(any(DeliveryPartner.class))).thenReturn(testPartner);
            when(deliveryPartnerMapper.toResponseDto(testPartner)).thenReturn(testResponseDto);

            DeliveryPartnerResponseDto response = deliveryPartnerService.updateMyStatus("delivery@example.com", request);

            assertNotNull(response);
            assertEquals(12.34, testPartner.getCurrentLatitude());
            assertNull(testPartner.getCurrentLongitude());
            assertFalse(testPartner.isOnline());
        }
    }
}
