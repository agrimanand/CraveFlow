package com.craveflow.dto;

import com.craveflow.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderSummaryResponseDto(
        UUID id,
        UUID customerId,
        String customerName,
        UUID restaurantId,
        String restaurantName,
        OrderStatus status,
        int totalItems,
        BigDecimal totalAmount,
        Instant placedAt,
        String paymentMethod,
        String paymentStatus
) {
    public OrderSummaryResponseDto(
            UUID id,
            UUID customerId,
            String customerName,
            UUID restaurantId,
            String restaurantName,
            OrderStatus status,
            int totalItems,
            BigDecimal totalAmount,
            Instant placedAt
    ) {
        this(id, customerId, customerName, restaurantId, restaurantName, status, totalItems, totalAmount, placedAt, null, null);
    }
}
