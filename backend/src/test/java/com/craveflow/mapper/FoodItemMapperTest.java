package com.craveflow.mapper;

import com.craveflow.dto.FoodItemDetailResponse;
import com.craveflow.dto.FoodItemResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.craveflow.entity.Restaurant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FoodItemMapperTest {

    private FoodItemMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new FoodItemMapper(new ObjectMapper());
    }

    private FoodItem buildItem() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(UUID.randomUUID());
        restaurant.setName("Test Restaurant");

        FoodCategory category = new FoodCategory();
        category.setId(UUID.randomUUID());
        category.setName("Burgers");

        FoodItem item = new FoodItem();
        item.setId(UUID.randomUUID());
        item.setName("Classic Burger");
        item.setDescription("A delicious burger");
        item.setImage("burger.jpg");
        item.setPrice(new BigDecimal("299.00"));
        item.setVegetarian(false);
        item.setBestseller(true);
        item.setRating(new BigDecimal("4.8"));
        item.setAvailable(true);
        item.setRestaurant(restaurant);
        item.setCategory(category);
        item.setIngredients("Beef patty, Cheddar, Brioche bun");
        return item;
    }

    @Test
    void toResponse_mapsAllFields() {
        FoodItem item = buildItem();
        FoodItemResponse response = mapper.toResponse(item);

        assertEquals(item.getId(), response.id());
        assertEquals("Classic Burger", response.name());
        assertEquals("A delicious burger", response.description());
        assertEquals("burger.jpg", response.image());
        assertEquals(new BigDecimal("299.00"), response.price());
        assertFalse(response.isVegetarian());
        assertTrue(response.isBestseller());
        assertEquals(new BigDecimal("4.8"), response.rating());
        assertTrue(response.isAvailable());
    }

    @Test
    void toDetailResponse_includesRestaurantAndCategoryContext() {
        FoodItem item = buildItem();
        FoodItemDetailResponse detail = mapper.toDetailResponse(item);

        assertEquals(item.getRestaurant().getId(), detail.restaurantId());
        assertEquals("Test Restaurant", detail.restaurantName());
        assertEquals(item.getCategory().getId(), detail.categoryId());
        assertEquals("Burgers", detail.categoryName());
    }

    @Test
    void toDetailResponse_parsesCommaSeparatedIngredients() {
        FoodItem item = buildItem();
        item.setIngredients("Beef patty, Cheddar, Brioche bun");

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);

        assertEquals(3, detail.ingredients().size());
        assertEquals("Beef patty", detail.ingredients().get(0));
        assertEquals("Cheddar", detail.ingredients().get(1));
        assertEquals("Brioche bun", detail.ingredients().get(2));
    }

    @Test
    void toDetailResponse_nullIngredients_returnsEmptyList() {
        FoodItem item = buildItem();
        item.setIngredients(null);

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);
        assertTrue(detail.ingredients().isEmpty());
    }

    @Test
    void toDetailResponse_blankIngredients_returnsEmptyList() {
        FoodItem item = buildItem();
        item.setIngredients("   ");

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);
        assertTrue(detail.ingredients().isEmpty());
    }

    @Test
    void toDetailResponse_parsesValidCustomizationsJson() {
        FoodItem item = buildItem();
        item.setCustomizationsJson("""
                [{"id":"sauce","name":"Sauce","type":"radio","required":true,
                  "options":[{"id":"house","name":"House","price":0}]}]
                """);

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);

        assertEquals(1, detail.customizations().size());
        assertEquals("sauce", detail.customizations().get(0).id());
        assertEquals("radio", detail.customizations().get(0).type());
        assertTrue(detail.customizations().get(0).required());
        assertEquals(1, detail.customizations().get(0).options().size());
    }

    @Test
    void toDetailResponse_nullCustomizationsJson_returnsEmptyList() {
        FoodItem item = buildItem();
        item.setCustomizationsJson(null);

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);
        assertTrue(detail.customizations().isEmpty());
    }

    @Test
    void toDetailResponse_malformedJson_returnsEmptyListWithoutThrowing() {
        FoodItem item = buildItem();
        item.setCustomizationsJson("{not valid json[[[");

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);
        assertNotNull(detail);
        assertTrue(detail.customizations().isEmpty());
    }

    @Test
    void toDetailResponse_nullCategory_setsNullCategoryFields() {
        FoodItem item = buildItem();
        item.setCategory(null);

        FoodItemDetailResponse detail = mapper.toDetailResponse(item);

        assertNull(detail.categoryId());
        assertNull(detail.categoryName());
    }
}
