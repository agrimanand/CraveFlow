package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record FoodItemDetailResponse(
        UUID id,
        String name,
        String description,
        String image,
        BigDecimal price,
        boolean isVegetarian,
        boolean isBestseller,
        BigDecimal rating,
        boolean isAvailable,
        UUID categoryId,
        String categoryName,
        UUID restaurantId,
        String restaurantName,
        List<String> ingredients,
        List<CustomizationResponse> customizations
) {
}
