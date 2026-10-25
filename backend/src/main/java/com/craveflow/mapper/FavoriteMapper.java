package com.craveflow.mapper;

import com.craveflow.dto.FavoriteResponseDto;
import com.craveflow.entity.Favorite;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.RestaurantCategory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FavoriteMapper {

    public FavoriteResponseDto toResponseDto(Favorite favorite) {
        if (favorite == null) {
            return null;
        }

        Restaurant restaurant = favorite.getRestaurant();

        return new FavoriteResponseDto(
                favorite.getId(),
                restaurant != null ? restaurant.getId() : null,
                restaurant != null ? restaurant.getName() : null,
                restaurant != null ? restaurant.getLogo() : null,
                restaurant != null ? restaurant.getRating() : null,
                restaurant != null ? restaurant.getReviewCount() : 0,
                restaurant != null ? restaurant.getDeliveryFee() : null,
                restaurant != null && restaurant.isOpen(),
                restaurant != null ? categoryNames(restaurant) : List.of(),
                favorite.getCreatedAt()
        );
    }

    private List<String> categoryNames(Restaurant restaurant) {
        return restaurant.getCategories().stream()
                .map(RestaurantCategory::getName)
                .sorted()
                .toList();
    }
}
