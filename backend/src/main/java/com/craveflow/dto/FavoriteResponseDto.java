package com.craveflow.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FavoriteResponseDto(
        UUID id,
        UUID restaurantId,
        String restaurantName,
        String restaurantLogo,
        BigDecimal restaurantRating,
        int restaurantReviewCount,
        BigDecimal deliveryFee,
        boolean isOpen,
        List<String> categories,
        Instant addedAt
) {
}
