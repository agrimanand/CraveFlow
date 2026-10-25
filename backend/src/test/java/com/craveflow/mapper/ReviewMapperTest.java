package com.craveflow.mapper;

import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.entity.Order;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.Review;
import com.craveflow.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewMapperTest {

    private ReviewMapper reviewMapper;

    @BeforeEach
    void setUp() {
        reviewMapper = new ReviewMapper();
    }

    @Test
    void toResponseDto_mapsAllFields() {
        UUID reviewId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID restaurantId = UUID.randomUUID();

        User user = User.builder().name("Alice").build();
        user.setId(userId);

        Restaurant restaurant = Restaurant.builder().name("Burger House").build();
        restaurant.setId(restaurantId);

        Order order = new Order();
        order.setId(orderId);

        Instant now = Instant.now();
        Review review = Review.builder()
                .user(user)
                .restaurant(restaurant)
                .order(order)
                .rating(5)
                .comment("Delicious food and fast delivery!")
                .build();
        review.setId(reviewId);
        review.setCreatedAt(now);
        review.setUpdatedAt(now);

        ReviewResponseDto dto = reviewMapper.toResponseDto(review);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(reviewId);
        assertThat(dto.orderId()).isEqualTo(orderId);
        assertThat(dto.customerId()).isEqualTo(userId);
        assertThat(dto.customerName()).isEqualTo("Alice");
        assertThat(dto.restaurantId()).isEqualTo(restaurantId);
        assertThat(dto.restaurantName()).isEqualTo("Burger House");
        assertThat(dto.rating()).isEqualTo(5);
        assertThat(dto.comment()).isEqualTo("Delicious food and fast delivery!");
    }

    @Test
    void toResponseDto_nullReturnsNull() {
        assertThat(reviewMapper.toResponseDto(null)).isNull();
    }
}
