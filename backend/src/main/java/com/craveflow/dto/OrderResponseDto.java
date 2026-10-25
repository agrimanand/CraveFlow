package com.craveflow.dto;

import com.craveflow.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponseDto(
        UUID id,
        UUID customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        UUID restaurantId,
        String restaurantName,
        UUID deliveryAddressId,
        String deliveryAddress,
        OrderStatus status,
        BigDecimal subtotal,
        BigDecimal deliveryFee,
        BigDecimal tax,
        BigDecimal discount,
        BigDecimal totalAmount,
        String specialInstructions,
        Instant placedAt,
        List<OrderItemResponseDto> items,
        Instant createdAt,
        Instant updatedAt
) {
}
