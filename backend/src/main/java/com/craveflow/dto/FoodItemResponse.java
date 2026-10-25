package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record FoodItemResponse(
        UUID id,
        String name,
        String description,
        String image,
        BigDecimal price,
        boolean isVegetarian,
        boolean isBestseller,
        BigDecimal rating,
        boolean isAvailable
) {
}
