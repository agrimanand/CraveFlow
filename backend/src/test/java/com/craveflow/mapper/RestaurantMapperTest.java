package com.craveflow.mapper;

import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.RestaurantCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RestaurantMapperTest {

    private final RestaurantMapper mapper = new RestaurantMapper();

    private Restaurant buildRestaurant() {
        RestaurantCategory cat1 = new RestaurantCategory();
        cat1.setName("Burgers");
        RestaurantCategory cat2 = new RestaurantCategory();
        cat2.setName("American");

        Restaurant restaurant = new Restaurant();
        restaurant.setId(UUID.randomUUID());
        restaurant.setName("The Burger House");
        restaurant.setDescription("Juicy burgers");
        restaurant.setLogo("logo.jpg");
        restaurant.setCoverImage("cover.jpg");
        restaurant.setRating(new BigDecimal("4.8"));
        restaurant.setReviewCount(2400);
        restaurant.setDeliveryFee(new BigDecimal("30.00"));
        restaurant.setEstimatedDeliveryMin(25);
        restaurant.setEstimatedDeliveryMax(30);
        restaurant.setPriceRange("$$");
        restaurant.setOpen(true);
        restaurant.setHasOffer(true);
        restaurant.setOfferText("20% OFF");
        restaurant.setAddress("42, MG Road, Bangalore");
        restaurant.setOpeningHours("11 AM - 11 PM");
        restaurant.setPhone("+911234567890");
        restaurant.setCategories(new HashSet<>(Set.of(cat1, cat2)));
        return restaurant;
    }

    @Test
    void toResponse_mapsAllFields() {
        Restaurant restaurant = buildRestaurant();
        RestaurantResponse response = mapper.toResponse(restaurant);

        assertEquals(restaurant.getId(), response.id());
        assertEquals("The Burger House", response.name());
        assertEquals(new BigDecimal("4.8"), response.rating());
        assertEquals(2400, response.reviewCount());
        assertEquals(new BigDecimal("30.00"), response.deliveryFee());
        assertEquals(25, response.estimatedDeliveryMin());
        assertEquals(30, response.estimatedDeliveryMax());
        assertEquals("$$", response.priceRange());
        assertTrue(response.isOpen());
        assertTrue(response.hasOffer());
        assertEquals("20% OFF", response.offerText());
    }

    @Test
    void toResponse_categoriesAreSortedAlphabetically() {
        Restaurant restaurant = buildRestaurant();
        RestaurantResponse response = mapper.toResponse(restaurant);

        assertEquals(2, response.categories().size());
        assertEquals("American", response.categories().get(0));
        assertEquals("Burgers", response.categories().get(1));
    }

    @Test
    void toResponse_emptyCategoriesSet_returnsEmptyList() {
        Restaurant restaurant = buildRestaurant();
        restaurant.setCategories(new HashSet<>());

        RestaurantResponse response = mapper.toResponse(restaurant);
        assertTrue(response.categories().isEmpty());
    }

    @Test
    void toDetailResponse_includesAddressAndHours() {
        Restaurant restaurant = buildRestaurant();
        RestaurantDetailResponse detail = mapper.toDetailResponse(restaurant);

        assertEquals("42, MG Road, Bangalore", detail.address());
        assertEquals("11 AM - 11 PM", detail.openingHours());
        assertEquals("+911234567890", detail.phone());
    }

    @Test
    void toResponse_distanceIsAlwaysNull() {
        // distance requires caller coordinates — mapper always returns null
        Restaurant restaurant = buildRestaurant();
        RestaurantResponse response = mapper.toResponse(restaurant);
        assertNull(response.distance());
    }
}
