package com.craveflow.mapper;

import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.RestaurantCategory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RestaurantMapper {

    public RestaurantResponse toResponse(Restaurant restaurant) {
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getLogo(),
                restaurant.getCoverImage(),
                restaurant.getRating(),
                restaurant.getReviewCount(),
                restaurant.getDeliveryFee(),
                restaurant.getEstimatedDeliveryMin(),
                restaurant.getEstimatedDeliveryMax(),
                null, // distance requires caller coordinates; resolved once geo search lands
                restaurant.getPriceRange(),
                restaurant.isOpen(),
                false, // pure-veg flag is derived from menu composition; not modelled yet
                categoryNames(restaurant),
                restaurant.isHasOffer(),
                restaurant.getOfferText(),
                restaurant.getAddress(),
                restaurant.getServiceableLocalities()
        );
    }

    public RestaurantDetailResponse toDetailResponse(Restaurant restaurant) {
        return new RestaurantDetailResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getLogo(),
                restaurant.getCoverImage(),
                restaurant.getRating(),
                restaurant.getReviewCount(),
                restaurant.getDeliveryFee(),
                restaurant.getEstimatedDeliveryMin(),
                restaurant.getEstimatedDeliveryMax(),
                null, // distance requires caller coordinates; resolved once geo search lands
                restaurant.getPriceRange(),
                restaurant.isOpen(),
                restaurant.getAddress(),
                restaurant.getOpeningHours(),
                restaurant.getPhone(),
                categoryNames(restaurant),
                restaurant.isHasOffer(),
                restaurant.getOfferText(),
                restaurant.getServiceableLocalities()
        );
    }

    private List<String> categoryNames(Restaurant restaurant) {
        return restaurant.getCategories().stream()
                .map(RestaurantCategory::getName)
                .sorted()
                .toList();
    }
}
