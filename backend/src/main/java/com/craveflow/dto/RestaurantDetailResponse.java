package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RestaurantDetailResponse(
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
        String address,
        String openingHours,
        String phone,
        List<String> categories,
        boolean hasOffer,
        String offerText,
        String serviceableLocalities
) {
    public RestaurantDetailResponse(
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
            String address,
            String openingHours,
            String phone,
            List<String> categories,
            boolean hasOffer,
            String offerText
    ) {
        this(id, name, description, logo, coverImage, rating, reviewCount, deliveryFee,
             estimatedDeliveryMin, estimatedDeliveryMax, distance, priceRange, isOpen,
             address, openingHours, phone, categories, hasOffer, offerText, null);
    }
}
