package com.craveflow.service;

import com.craveflow.dto.DeliveryLocationUpdateRequest;
import com.craveflow.dto.DeliveryPartnerSummaryDto;
import com.craveflow.dto.DeliveryTrackingResponseDto;
import com.craveflow.entity.*;
import com.craveflow.enums.DeliveryStatus;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class DeliveryTrackingService {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryLocationRepository deliveryLocationRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public DeliveryTrackingService(DeliveryRepository deliveryRepository,
                                   DeliveryLocationRepository deliveryLocationRepository,
                                   DeliveryPartnerRepository deliveryPartnerRepository,
                                   OrderRepository orderRepository,
                                   UserRepository userRepository,
                                   SimpMessagingTemplate messagingTemplate) {
        this.deliveryRepository = deliveryRepository;
        this.deliveryLocationRepository = deliveryLocationRepository;
        this.deliveryPartnerRepository = deliveryPartnerRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public DeliveryTrackingResponseDto getTracking(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        Delivery delivery = deliveryRepository.findByOrderIdWithDetails(orderId)
                .orElseGet(() -> createInitialDelivery(order));

        validateTrackingAccess(user, order, delivery);

        return buildTrackingResponse(order, delivery);
    }

    @Transactional
    public DeliveryTrackingResponseDto updateLocation(String userEmail, UUID orderId, DeliveryLocationUpdateRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot update location for an already delivered order.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot update location for a cancelled order.");
        }

        if (request.latitude() == null || request.latitude() < -90.0 || request.latitude() > 90.0) {
            throw new BadRequestException("Latitude must be between -90 and 90.");
        }

        if (request.longitude() == null || request.longitude() < -180.0 || request.longitude() > 180.0) {
            throw new BadRequestException("Longitude must be between -180 and 180.");
        }

        Delivery delivery = deliveryRepository.findByOrderIdWithDetails(orderId)
                .orElseGet(() -> createInitialDelivery(order));

        if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
            throw new BadRequestException("Cannot update location for an already delivered order.");
        }

        DeliveryPartner partner = null;
        if (user.getRole() == Role.DELIVERY_PARTNER) {
            partner = deliveryPartnerRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new BadRequestException("Delivery partner profile not found for user."));

            if (delivery.getDeliveryPartner() == null || !delivery.getDeliveryPartner().getId().equals(partner.getId())) {
                throw new BadRequestException("You are not the assigned delivery partner for this order.");
            }

            partner.setCurrentLatitude(request.latitude());
            partner.setCurrentLongitude(request.longitude());
            deliveryPartnerRepository.save(partner);
        } else if (user.getRole() != Role.ADMIN) {
            throw new BadRequestException("You do not have permission to update delivery location.");
        }

        DeliveryLocation location = DeliveryLocation.builder()
                .delivery(delivery)
                .latitude(request.latitude())
                .longitude(request.longitude())
                .recordedAt(Instant.now())
                .build();
        deliveryLocationRepository.save(location);

        Double rLat = order.getRestaurant() != null ? order.getRestaurant().getLatitude() : null;
        Double rLng = order.getRestaurant() != null ? order.getRestaurant().getLongitude() : null;
        Double dLat = order.getDeliveryAddress() != null ? order.getDeliveryAddress().getLatitude() : null;
        Double dLng = order.getDeliveryAddress() != null ? order.getDeliveryAddress().getLongitude() : null;

        DeliveryTrackingResponseDto responseDto = buildTrackingResponseWithLocation(order, delivery, request.latitude(), request.longitude(), rLat, rLng, dLat, dLng, location.getRecordedAt());

        // Broadcast to WebSocket subscribers
        try {
            String destination = "/topic/orders/" + orderId + "/tracking";
            messagingTemplate.convertAndSend(destination, responseDto);
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket tracking update for order {}: {}", orderId, ex.getMessage());
        }

        return responseDto;
    }

    @Transactional(readOnly = true)
    public List<DeliveryTrackingResponseDto> getAvailableDeliveries(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));
        if (user.getRole() != Role.DELIVERY_PARTNER && user.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only delivery partners can view available deliveries.");
        }

        List<OrderStatus> eligibleStatuses = List.of(OrderStatus.READY_FOR_PICKUP, OrderStatus.PREPARING, OrderStatus.CONFIRMED);
        List<Order> orders = orderRepository.findByStatusInOrderByPlacedAtDesc(eligibleStatuses);

        List<DeliveryTrackingResponseDto> result = new ArrayList<>();
        for (Order order : orders) {
            Delivery delivery = deliveryRepository.findByOrderIdWithDetails(order.getId())
                    .orElseGet(() -> createInitialDelivery(order));
            if (delivery.getDeliveryPartner() == null && delivery.getStatus() == DeliveryStatus.UNASSIGNED) {
                result.add(buildTrackingResponse(order, delivery));
            }
        }
        return result;
    }

    @Transactional
    public DeliveryTrackingResponseDto acceptDelivery(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        DeliveryPartner partner = deliveryPartnerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Delivery partner profile not found for user."));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot accept a completed or cancelled order.");
        }

        Delivery delivery = deliveryRepository.findByOrderIdWithDetails(orderId)
                .orElseGet(() -> createInitialDelivery(order));

        if (delivery.getDeliveryPartner() != null && !delivery.getDeliveryPartner().getId().equals(partner.getId())) {
            throw new BadRequestException("This delivery has already been accepted by another partner.");
        }

        delivery.setDeliveryPartner(partner);
        delivery.setStatus(DeliveryStatus.ASSIGNED);
        delivery.setAssignedAt(Instant.now());
        Delivery savedDelivery = deliveryRepository.save(delivery);

        DeliveryTrackingResponseDto responseDto = buildTrackingResponse(order, savedDelivery);

        // Broadcast to WebSocket tracking
        try {
            String destination = "/topic/orders/" + orderId + "/tracking";
            messagingTemplate.convertAndSend(destination, responseDto);
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket tracking update for order {}: {}", orderId, ex.getMessage());
        }

        return responseDto;
    }

    @Transactional(readOnly = true)
    public List<DeliveryTrackingResponseDto> getMyDeliveries(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        DeliveryPartner partner = deliveryPartnerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BadRequestException("Delivery partner profile not found for user."));

        List<Delivery> deliveries = deliveryRepository.findByDeliveryPartnerId(partner.getId());
        List<DeliveryTrackingResponseDto> result = new ArrayList<>();
        for (Delivery delivery : deliveries) {
            if (delivery.getOrder() != null && delivery.getStatus() != DeliveryStatus.DELIVERED && delivery.getOrder().getStatus() != OrderStatus.CANCELLED) {
                result.add(buildTrackingResponse(delivery.getOrder(), delivery));
            }
        }
        return result;
    }

    private Delivery createInitialDelivery(Order order) {
        Delivery delivery = Delivery.builder()
                .order(order)
                .status(DeliveryStatus.UNASSIGNED)
                .estimatedArrivalMinutes(30)
                .build();
        return deliveryRepository.save(delivery);
    }

    private void validateTrackingAccess(User user, Order order, Delivery delivery) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.CUSTOMER) {
            if (!order.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to view tracking for this order.");
            }
            return;
        }

        if (user.getRole() == Role.RESTAURANT_OWNER) {
            if (order.getRestaurant() != null && order.getRestaurant().getOwner().getId().equals(user.getId())) {
                return;
            }
            throw new BadRequestException("You do not have permission to view tracking for this order.");
        }

        if (user.getRole() == Role.DELIVERY_PARTNER) {
            Optional<DeliveryPartner> partnerOpt = deliveryPartnerRepository.findByUserId(user.getId());
            if (partnerOpt.isPresent() && delivery.getDeliveryPartner() != null &&
                    delivery.getDeliveryPartner().getId().equals(partnerOpt.get().getId())) {
                return;
            }
            throw new BadRequestException("You do not have permission to view tracking for this order.");
        }

        throw new BadRequestException("You do not have permission to view tracking for this order.");
    }

    private DeliveryTrackingResponseDto buildTrackingResponse(Order order, Delivery delivery) {
        DeliveryLocation latestLocation = deliveryLocationRepository.findTopByDeliveryIdOrderByRecordedAtDesc(delivery.getId());

        Double lat = null;
        Double lng = null;
        Instant recordedAt = delivery.getUpdatedAt() != null ? delivery.getUpdatedAt() : delivery.getCreatedAt();

        if (latestLocation != null) {
            lat = latestLocation.getLatitude();
            lng = latestLocation.getLongitude();
            recordedAt = latestLocation.getRecordedAt();
        } else if (delivery.getDeliveryPartner() != null && delivery.getDeliveryPartner().getCurrentLatitude() != null) {
            lat = delivery.getDeliveryPartner().getCurrentLatitude();
            lng = delivery.getDeliveryPartner().getCurrentLongitude();
        } else if (order.getRestaurant() != null) {
            lat = order.getRestaurant().getLatitude();
            lng = order.getRestaurant().getLongitude();
        }

        Double rLat = order.getRestaurant() != null ? order.getRestaurant().getLatitude() : null;
        Double rLng = order.getRestaurant() != null ? order.getRestaurant().getLongitude() : null;
        Double dLat = order.getDeliveryAddress() != null ? order.getDeliveryAddress().getLatitude() : null;
        Double dLng = order.getDeliveryAddress() != null ? order.getDeliveryAddress().getLongitude() : null;

        return buildTrackingResponseWithLocation(order, delivery, lat, lng, rLat, rLng, dLat, dLng, recordedAt);
    }

    private DeliveryTrackingResponseDto buildTrackingResponseWithLocation(Order order, Delivery delivery, Double lat, Double lng, Double rLat, Double rLng, Double dLat, Double dLng, Instant lastUpdatedAt) {
        DeliveryPartnerSummaryDto partnerDto = null;
        if (delivery.getDeliveryPartner() != null) {
            DeliveryPartner partner = delivery.getDeliveryPartner();
            String partnerName = partner.getUser() != null ? partner.getUser().getName() : "Delivery Partner";
            String partnerPhone = partner.getUser() != null ? partner.getUser().getPhone() : null;
            partnerDto = new DeliveryPartnerSummaryDto(
                    partner.getId(),
                    partnerName,
                    partnerPhone,
                    partner.getVehicleType(),
                    partner.getVehicleNumber(),
                    partner.getRating()
            );
        }

        String rName = order.getRestaurant() != null ? order.getRestaurant().getName() : "Shahbad Restaurant";
        String rAddress = order.getRestaurant() != null ? order.getRestaurant().getAddress() : "Shahbad Markanda, Haryana";
        String dAddress = "Shahbad Markanda, Haryana 136135";
        if (order.getDeliveryAddress() != null) {
            StringBuilder sb = new StringBuilder();
            if (order.getDeliveryAddress().getAddressLine1() != null) sb.append(order.getDeliveryAddress().getAddressLine1());
            if (order.getDeliveryAddress().getAddressLine2() != null && !order.getDeliveryAddress().getAddressLine2().isBlank()) {
                sb.append(", ").append(order.getDeliveryAddress().getAddressLine2());
            }
            if (order.getDeliveryAddress().getCity() != null) sb.append(", ").append(order.getDeliveryAddress().getCity());
            dAddress = sb.toString();
        }

        return new DeliveryTrackingResponseDto(
                order.getId(),
                delivery.getId(),
                lat,
                lng,
                delivery.getStatus(),
                order.getStatus(),
                rLat,
                rLng,
                dLat,
                dLng,
                delivery.getEstimatedArrivalMinutes(),
                lastUpdatedAt != null ? lastUpdatedAt : Instant.now(),
                partnerDto,
                rName,
                rAddress,
                dAddress
        );
    }
}
