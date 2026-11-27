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
        String offerText,
        String address,
        String serviceableLocalities
) {
    public RestaurantResponse(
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
        this(id, name, description, logo, coverImage, rating, reviewCount, deliveryFee,
             estimatedDeliveryMin, estimatedDeliveryMax, distance, priceRange, isOpen,
             isVegetarian, categories, hasOffer, offerText, null, null);
    }
}
