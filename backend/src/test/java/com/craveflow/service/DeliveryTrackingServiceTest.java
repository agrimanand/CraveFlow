package com.craveflow.service;

import com.craveflow.dto.DeliveryLocationUpdateRequest;
import com.craveflow.dto.DeliveryTrackingResponseDto;
import com.craveflow.entity.*;
import com.craveflow.enums.*;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryTrackingServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryLocationRepository deliveryLocationRepository;

    @Mock
    private DeliveryPartnerRepository deliveryPartnerRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private DeliveryTrackingService deliveryTrackingService;

    private User customer;
    private User otherCustomer;
    private User partnerUser;
    private User otherPartnerUser;
    private DeliveryPartner deliveryPartner;
    private DeliveryPartner otherPartner;
    private Restaurant restaurant;
    private Order order;
    private Delivery delivery;

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .name("Alice")
                .email("alice@test.com")
                .role(Role.CUSTOMER)
                .build();
        customer.setId(UUID.randomUUID());

        otherCustomer = User.builder()
                .name("Bob")
                .email("bob@test.com")
                .role(Role.CUSTOMER)
                .build();
        otherCustomer.setId(UUID.randomUUID());

        partnerUser = User.builder()
                .name("Rider Dave")
                .email("rider@test.com")
                .phone("+919876543210")
                .role(Role.DELIVERY_PARTNER)
                .build();
        partnerUser.setId(UUID.randomUUID());

        otherPartnerUser = User.builder()
                .name("Rider Eve")
                .email("eve@test.com")
                .role(Role.DELIVERY_PARTNER)
                .build();
        otherPartnerUser.setId(UUID.randomUUID());

        deliveryPartner = DeliveryPartner.builder()
                .user(partnerUser)
                .vehicleType(VehicleType.BIKE)
                .vehicleNumber("KA-01-AB-1234")
                .rating(new BigDecimal("4.8"))
                .isOnline(true)
                .isAvailable(true)
                .build();
        deliveryPartner.setId(UUID.randomUUID());

        otherPartner = DeliveryPartner.builder()
                .user(otherPartnerUser)
                .vehicleType(VehicleType.SCOOTER)
                .build();
        otherPartner.setId(UUID.randomUUID());

        restaurant = Restaurant.builder()
                .name("Burger Hub")
                .latitude(12.9716)
                .longitude(77.5946)
                .build();
        restaurant.setId(UUID.randomUUID());

        order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.OUT_FOR_DELIVERY)
                .totalAmount(new BigDecimal("400.00"))
                .placedAt(Instant.now())
                .build();
        order.setId(UUID.randomUUID());

        delivery = Delivery.builder()
                .order(order)
                .deliveryPartner(deliveryPartner)
                .status(DeliveryStatus.OUT_FOR_DELIVERY)
                .estimatedArrivalMinutes(15)
                .build();
        delivery.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Get Tracking - Customer views own order tracking successfully")
    void getTracking_customerViewsOwn_success() {
        DeliveryLocation loc = DeliveryLocation.builder()
                .delivery(delivery)
                .latitude(12.9720)
                .longitude(77.5950)
                .recordedAt(Instant.now())
                .build();

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(deliveryRepository.findByOrderIdWithDetails(order.getId())).thenReturn(Optional.of(delivery));
        when(deliveryLocationRepository.findTopByDeliveryIdOrderByRecordedAtDesc(delivery.getId())).thenReturn(loc);

        DeliveryTrackingResponseDto response = deliveryTrackingService.getTracking("alice@test.com", order.getId());

        assertThat(response).isNotNull();
        assertThat(response.orderId()).isEqualTo(order.getId());
        assertThat(response.trackingId()).isEqualTo(delivery.getId());
        assertThat(response.latitude()).isEqualTo(12.9720);
        assertThat(response.longitude()).isEqualTo(77.5950);
        assertThat(response.deliveryStatus()).isEqualTo(DeliveryStatus.OUT_FOR_DELIVERY);
        assertThat(response.deliveryPartner()).isNotNull();
        assertThat(response.deliveryPartner().name()).isEqualTo("Rider Dave");
        assertThat(response.deliveryPartner().vehicleType()).isEqualTo(VehicleType.BIKE);
    }

    @Test
    @DisplayName("Get Tracking - Other customer denied access")
    void getTracking_otherCustomer_denied() {
        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(otherCustomer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(deliveryRepository.findByOrderIdWithDetails(order.getId())).thenReturn(Optional.of(delivery));

        assertThatThrownBy(() -> deliveryTrackingService.getTracking("bob@test.com", order.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    @DisplayName("Update Location - Assigned delivery partner updates GPS successfully")
    void updateLocation_assignedPartner_success() {
        DeliveryLocationUpdateRequest req = new DeliveryLocationUpdateRequest(12.9750, 77.5960);

        when(userRepository.findByEmail("rider@test.com")).thenReturn(Optional.of(partnerUser));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(deliveryRepository.findByOrderIdWithDetails(order.getId())).thenReturn(Optional.of(delivery));
        when(deliveryPartnerRepository.findByUserId(partnerUser.getId())).thenReturn(Optional.of(deliveryPartner));
        when(deliveryLocationRepository.save(any(DeliveryLocation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeliveryTrackingResponseDto response = deliveryTrackingService.updateLocation("rider@test.com", order.getId(), req);

        assertThat(response).isNotNull();
        assertThat(response.latitude()).isEqualTo(12.9750);
        assertThat(response.longitude()).isEqualTo(77.5960);

        verify(deliveryLocationRepository).save(any(DeliveryLocation.class));
        verify(deliveryPartnerRepository).save(deliveryPartner);
        verify(messagingTemplate).convertAndSend(eq("/topic/orders/" + order.getId() + "/tracking"), any(DeliveryTrackingResponseDto.class));
    }

    @Test
    @DisplayName("Update Location - Unassigned partner rejected")
    void updateLocation_unassignedPartner_rejected() {
        DeliveryLocationUpdateRequest req = new DeliveryLocationUpdateRequest(12.9750, 77.5960);

        when(userRepository.findByEmail("eve@test.com")).thenReturn(Optional.of(otherPartnerUser));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(deliveryRepository.findByOrderIdWithDetails(order.getId())).thenReturn(Optional.of(delivery));
        when(deliveryPartnerRepository.findByUserId(otherPartnerUser.getId())).thenReturn(Optional.of(otherPartner));

        assertThatThrownBy(() -> deliveryTrackingService.updateLocation("eve@test.com", order.getId(), req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not the assigned delivery partner");
    }

    @Test
    @DisplayName("Update Location - Delivered order rejected")
    void updateLocation_deliveredOrder_rejected() {
        order.setStatus(OrderStatus.DELIVERED);
        DeliveryLocationUpdateRequest req = new DeliveryLocationUpdateRequest(12.9750, 77.5960);

        when(userRepository.findByEmail("rider@test.com")).thenReturn(Optional.of(partnerUser));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> deliveryTrackingService.updateLocation("rider@test.com", order.getId(), req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot update location for an already delivered order");
    }

    @Test
    @DisplayName("Update Location - Cancelled order rejected")
    void updateLocation_cancelledOrder_rejected() {
        order.setStatus(OrderStatus.CANCELLED);
        DeliveryLocationUpdateRequest req = new DeliveryLocationUpdateRequest(12.9750, 77.5960);

        when(userRepository.findByEmail("rider@test.com")).thenReturn(Optional.of(partnerUser));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> deliveryTrackingService.updateLocation("rider@test.com", order.getId(), req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot update location for a cancelled order");
    }

    @Test
    @DisplayName("Update Location - Invalid latitude rejected")
    void updateLocation_invalidLatitude_rejected() {
        DeliveryLocationUpdateRequest req = new DeliveryLocationUpdateRequest(95.0, 77.5960);

        when(userRepository.findByEmail("rider@test.com")).thenReturn(Optional.of(partnerUser));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> deliveryTrackingService.updateLocation("rider@test.com", order.getId(), req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Latitude must be between -90 and 90");
    }
}
