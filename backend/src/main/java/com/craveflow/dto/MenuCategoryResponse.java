package com.craveflow.dto;

import java.util.List;
import java.util.UUID;

public record MenuCategoryResponse(
        UUID id,
        String name,
        String description,
        String image,
        int displayOrder,
        List<FoodItemResponse> items
) {
}
