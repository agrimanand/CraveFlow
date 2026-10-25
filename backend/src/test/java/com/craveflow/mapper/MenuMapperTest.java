package com.craveflow.mapper;

import com.craveflow.dto.MenuCategoryResponse;
import com.craveflow.dto.MenuResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MenuMapperTest {

    private MenuMapper menuMapper;
    private UUID restaurantId;
    private FoodCategory burgersCategory;
    private FoodCategory sidesCategory;

    @BeforeEach
    void setUp() {
        FoodItemMapper foodItemMapper = new FoodItemMapper(new ObjectMapper());
        menuMapper = new MenuMapper(foodItemMapper);
        restaurantId = UUID.randomUUID();

        burgersCategory = new FoodCategory();
        burgersCategory.setId(UUID.randomUUID());
        burgersCategory.setName("Burgers");
        burgersCategory.setDisplayOrder(1);

        sidesCategory = new FoodCategory();
        sidesCategory.setId(UUID.randomUUID());
        sidesCategory.setName("Sides");
        sidesCategory.setDisplayOrder(2);
    }

    private FoodItem buildItem(String name, FoodCategory category) {
        FoodItem item = new FoodItem();
        item.setId(UUID.randomUUID());
        item.setName(name);
        item.setPrice(new BigDecimal("199.00"));
        item.setAvailable(true);
        item.setCategory(category);
        return item;
    }

    @Test
    void toMenuResponse_groupsItemsByCategory() {
        FoodItem burger = buildItem("Smash Burger", burgersCategory);
        FoodItem fries = buildItem("Truffle Fries", sidesCategory);

        MenuResponse response = menuMapper.toMenuResponse(
                restaurantId,
                List.of(burgersCategory, sidesCategory),
                List.of(burger, fries)
        );

        assertEquals(restaurantId, response.restaurantId());
        assertEquals(2, response.totalItems());
        assertEquals(2, response.categories().size());
        assertEquals("Burgers", response.categories().get(0).name());
        assertEquals("Sides", response.categories().get(1).name());
    }

    @Test
    void toMenuResponse_omitsEmptyCategories() {
        FoodCategory emptyCategory = new FoodCategory();
        emptyCategory.setId(UUID.randomUUID());
        emptyCategory.setName("Seasonal");
        emptyCategory.setDisplayOrder(3);

        FoodItem burger = buildItem("Smash Burger", burgersCategory);

        MenuResponse response = menuMapper.toMenuResponse(
                restaurantId,
                List.of(burgersCategory, emptyCategory),
                List.of(burger)
        );

        assertEquals(1, response.categories().size());
        assertEquals("Burgers", response.categories().get(0).name());
    }

    @Test
    void toMenuResponse_uncategorizedItemsGoUnderOther() {
        FoodItem orphan = buildItem("Mystery Dish", null);

        MenuResponse response = menuMapper.toMenuResponse(
                restaurantId,
                List.of(burgersCategory),
                List.of(orphan)
        );

        assertEquals(1, response.categories().size());
        assertEquals(MenuMapper.UNCATEGORIZED_LABEL, response.categories().get(0).name());
        assertNull(response.categories().get(0).id());
    }

    @Test
    void toMenuResponse_categoriesSortedByDisplayOrder() {
        sidesCategory.setDisplayOrder(0); // lower than Burgers (1)
        FoodItem burger = buildItem("Burger", burgersCategory);
        FoodItem fries = buildItem("Fries", sidesCategory);

        MenuResponse response = menuMapper.toMenuResponse(
                restaurantId,
                List.of(burgersCategory, sidesCategory),
                List.of(burger, fries)
        );

        assertEquals("Sides", response.categories().get(0).name());
        assertEquals("Burgers", response.categories().get(1).name());
    }

    @Test
    void toMenuResponse_emptyItemsList_returnsEmptyCategories() {
        MenuResponse response = menuMapper.toMenuResponse(
                restaurantId,
                List.of(burgersCategory),
                List.of()
        );

        assertEquals(0, response.totalItems());
        assertTrue(response.categories().isEmpty());
    }

    @Test
    void toSearchResponse_derivesDistinctCategoriesFromItems() {
        FoodItem b1 = buildItem("Burger A", burgersCategory);
        FoodItem b2 = buildItem("Burger B", burgersCategory);
        FoodItem fries = buildItem("Fries", sidesCategory);

        MenuResponse response = menuMapper.toSearchResponse(restaurantId, List.of(b1, b2, fries));

        assertEquals(3, response.totalItems());
        assertEquals(2, response.categories().size());
    }

    @Test
    void toSearchResponse_emptyResults_returnsEmptyCategories() {
        MenuResponse response = menuMapper.toSearchResponse(restaurantId, List.of());

        assertEquals(0, response.totalItems());
        assertTrue(response.categories().isEmpty());
    }

    @Test
    void toCategoryResponse_mapsFieldsCorrectly() {
        FoodItem item = buildItem("Truffle Fries", sidesCategory);
        sidesCategory.setDescription("Side dishes");
        sidesCategory.setImage("sides.jpg");

        MenuCategoryResponse response = menuMapper.toCategoryResponse(sidesCategory, List.of(item));

        assertEquals(sidesCategory.getId(), response.id());
        assertEquals("Sides", response.name());
        assertEquals("Side dishes", response.description());
        assertEquals("sides.jpg", response.image());
        assertEquals(1, response.items().size());
        assertEquals("Truffle Fries", response.items().get(0).name());
    }
}
