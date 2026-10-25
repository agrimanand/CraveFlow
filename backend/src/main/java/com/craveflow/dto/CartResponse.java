package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID cartId,
        UUID restaurantId,
        String restaurantName,
        List<CartItemResponse> items,
        BigDecimal total
) {
}
