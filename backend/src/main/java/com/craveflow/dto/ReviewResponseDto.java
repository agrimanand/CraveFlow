package com.craveflow.dto;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponseDto(
        UUID id,
        UUID orderId,
        UUID customerId,
        String customerName,
        UUID restaurantId,
        String restaurantName,
        int rating,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
}
