package com.craveflow.controller;

import com.craveflow.dto.DeliveryLocationUpdateRequest;
import com.craveflow.dto.DeliveryTrackingResponseDto;
import com.craveflow.service.DeliveryTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@Tag(name = "Delivery Tracking", description = "Real-time delivery tracking and GPS coordinate updates")
public class DeliveryTrackingController {

    private final DeliveryTrackingService deliveryTrackingService;

    public DeliveryTrackingController(DeliveryTrackingService deliveryTrackingService) {
        this.deliveryTrackingService = deliveryTrackingService;
    }

    @Operation(summary = "Get delivery tracking details", description = "Returns live delivery status, GPS location coordinates, and partner info for an order")
    @ApiResponse(responseCode = "200", description = "Delivery tracking details")
    @ApiResponse(responseCode = "400", description = "Unauthorized tracking access or invalid UUID")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @GetMapping({"/orders/{orderId}/tracking", "/delivery/tracking/{orderId}"})
    public ResponseEntity<DeliveryTrackingResponseDto> getTracking(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID orderId
    ) {
        DeliveryTrackingResponseDto response = deliveryTrackingService.getTracking(authentication.getName(), orderId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update delivery partner location", description = "Updates live GPS coordinates for an assigned delivery and broadcasts via WebSocket")
    @ApiResponse(responseCode = "200", description = "Location updated and broadcasted")
    @ApiResponse(responseCode = "400", description = "Invalid coordinates, unassigned partner, or completed/cancelled order")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @PatchMapping("/delivery/tracking/{orderId}/location")
    @PreAuthorize("hasRole('DELIVERY_PARTNER') or hasRole('ADMIN')")
    public ResponseEntity<DeliveryTrackingResponseDto> updateLocation(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID orderId,
            @Valid @RequestBody DeliveryLocationUpdateRequest request
    ) {
        DeliveryTrackingResponseDto response = deliveryTrackingService.updateLocation(
                authentication.getName(), orderId, request
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get available deliveries", description = "Returns all unassigned orders ready for delivery pickup")
    @GetMapping("/delivery/available")
    @PreAuthorize("hasRole('DELIVERY_PARTNER') or hasRole('ADMIN')")
    public ResponseEntity<List<DeliveryTrackingResponseDto>> getAvailableDeliveries(Authentication authentication) {
        return ResponseEntity.ok(deliveryTrackingService.getAvailableDeliveries(authentication.getName()));
    }

    @Operation(summary = "Accept delivery assignment", description = "Assigns the authenticated delivery partner to the specified order")
    @PostMapping("/delivery/orders/{orderId}/accept")
    @PreAuthorize("hasRole('DELIVERY_PARTNER') or hasRole('ADMIN')")
    public ResponseEntity<DeliveryTrackingResponseDto> acceptDelivery(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID orderId
    ) {
        return ResponseEntity.ok(deliveryTrackingService.acceptDelivery(authentication.getName(), orderId));
    }

    @Operation(summary = "Get my active deliveries", description = "Returns active deliveries assigned to the authenticated delivery partner")
    @GetMapping("/delivery/my-deliveries")
    @PreAuthorize("hasRole('DELIVERY_PARTNER') or hasRole('ADMIN')")
    public ResponseEntity<List<DeliveryTrackingResponseDto>> getMyDeliveries(Authentication authentication) {
        return ResponseEntity.ok(deliveryTrackingService.getMyDeliveries(authentication.getName()));
    }
}
