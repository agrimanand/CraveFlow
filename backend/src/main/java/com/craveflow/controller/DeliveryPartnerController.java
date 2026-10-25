package com.craveflow.controller;

import com.craveflow.dto.DeliveryPartnerResponseDto;
import com.craveflow.dto.UpdateDeliveryPartnerStatusRequest;
import com.craveflow.service.DeliveryPartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/delivery-partners")
@Tag(name = "Delivery Partners", description = "Delivery partner endpoints")
public class DeliveryPartnerController {

    private final DeliveryPartnerService deliveryPartnerService;

    public DeliveryPartnerController(DeliveryPartnerService deliveryPartnerService) {
        this.deliveryPartnerService = deliveryPartnerService;
    }

    @Operation(summary = "Get delivery partner profile")
    @GetMapping("/me")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ResponseEntity<DeliveryPartnerResponseDto> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(deliveryPartnerService.getMyProfile(authentication.getName()));
    }

    @Operation(summary = "Update delivery partner status")
    @RequestMapping(value = "/me/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ResponseEntity<DeliveryPartnerResponseDto> updateMyStatus(
            Authentication authentication,
            @Valid @RequestBody UpdateDeliveryPartnerStatusRequest request) {
        return ResponseEntity.ok(deliveryPartnerService.updateMyStatus(authentication.getName(), request));
    }
}
