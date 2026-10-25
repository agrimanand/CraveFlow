package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID id,
        UUID foodItemId,
        String foodItemName,
        String foodItemImage,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {
}
