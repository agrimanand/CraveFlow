package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RestaurantResponse(
        UUID id,
        String name,
        String description,
        String logo,
        String coverImage,
        BigDecimal rating,
        int reviewCount,
        BigDecimal deliveryFee,
        Integer estimatedDeliveryMin,
        Integer estimatedDeliveryMax,
        Double distance,
        String priceRange,
        boolean isOpen,
        boolean isVegetarian,
        List<String> categories,
        boolean hasOffer,
        String offerText
) {
}
