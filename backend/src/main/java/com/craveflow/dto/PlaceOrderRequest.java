package com.craveflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record PlaceOrderRequest(
        @NotNull(message = "Delivery address ID is required")
        UUID deliveryAddressId,

        @Size(max = 500, message = "Special instructions must not exceed 500 characters")
        String specialInstructions,

        String couponCode,

        List<CartItemSyncDto> items
) {
    public PlaceOrderRequest(UUID deliveryAddressId, String specialInstructions) {
        this(deliveryAddressId, specialInstructions, null, null);
    }

    public PlaceOrderRequest(UUID deliveryAddressId, String specialInstructions, String couponCode) {
        this(deliveryAddressId, specialInstructions, couponCode, null);
    }
}
