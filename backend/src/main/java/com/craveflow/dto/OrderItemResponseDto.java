package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponseDto(
        UUID id,
        UUID foodItemId,
        String foodName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal totalPrice,
        String customizations
) {
}
