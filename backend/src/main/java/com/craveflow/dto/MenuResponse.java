package com.craveflow.dto;

import java.util.List;
import java.util.UUID;

public record MenuResponse(
        UUID restaurantId,
        int totalItems,
        List<MenuCategoryResponse> categories
) {
}
