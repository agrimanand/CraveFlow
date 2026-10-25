package com.craveflow.service;

import com.craveflow.dto.FoodItemDetailResponse;
import com.craveflow.dto.MenuCategoryResponse;
import com.craveflow.dto.MenuResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.craveflow.entity.Restaurant;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.FoodItemMapper;
import com.craveflow.mapper.MenuMapper;
import com.craveflow.repository.FoodCategoryRepository;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.RestaurantRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private FoodCategoryRepository foodCategoryRepository;
    @Mock
    private FoodItemRepository foodItemRepository;

    private MenuService menuService;
    private UUID restaurantId;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        FoodItemMapper foodItemMapper = new FoodItemMapper(new ObjectMapper());
        MenuMapper menuMapper = new MenuMapper(foodItemMapper);
        menuService = new MenuService(restaurantRepository, foodCategoryRepository, foodItemRepository, menuMapper, foodItemMapper);
        restaurantId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
    }

    @Test
    void getMenu_restaurantNotFound_throwsResourceNotFoundException() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> menuService.getMenu(restaurantId));
    }

    @Test
    void getMenu_success_returnsCategoriesWithItems() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);

        FoodCategory category = new FoodCategory();
        category.setId(categoryId);
        category.setName("Burgers");
        category.setDisplayOrder(1);

        FoodItem item = new FoodItem();
        item.setId(UUID.randomUUID());
        item.setName("Burger");
        item.setPrice(new BigDecimal("299"));
        item.setAvailable(true);
        item.setCategory(category);

        when(foodCategoryRepository.findByRestaurantIdOrderByDisplayOrderAsc(restaurantId))
                .thenReturn(List.of(category));
        when(foodItemRepository.findAvailableWithCategoryByRestaurantId(restaurantId))
                .thenReturn(List.of(item));

        MenuResponse response = menuService.getMenu(restaurantId);

        assertEquals(restaurantId, response.restaurantId());
        assertEquals(1, response.totalItems());
        assertEquals(1, response.categories().size());
        assertEquals("Burgers", response.categories().get(0).name());
    }

    @Test
    void searchMenu_blankQuery_throwsBadRequestException() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> menuService.searchMenu(restaurantId, "   "));
    }

    @Test
    void searchMenu_nullQuery_throwsBadRequestException() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> menuService.searchMenu(restaurantId, null));
    }

    @Test
    void searchMenu_restaurantNotFound_throwsResourceNotFoundException() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> menuService.searchMenu(restaurantId, "burger"));
    }

    @Test
    void getCategoryItems_categoryNotBelongingToRestaurant_throwsNotFound() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);
        when(foodCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> menuService.getCategoryItems(restaurantId, categoryId));
    }

    @Test
    void getCategoryItems_success_returnsCategory() {
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);

        FoodCategory category = new FoodCategory();
        category.setId(categoryId);
        category.setName("Sides");
        category.setDisplayOrder(2);

        when(foodCategoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(foodItemRepository.findByCategoryIdAndRestaurantIdAndIsAvailableTrueOrderByNameAsc(categoryId, restaurantId))
                .thenReturn(List.of());

        MenuCategoryResponse response = menuService.getCategoryItems(restaurantId, categoryId);
        assertEquals("Sides", response.name());
        assertTrue(response.items().isEmpty());
    }

    @Test
    void getFoodItem_itemNotBelongingToRestaurant_throwsNotFound() {
        UUID itemId = UUID.randomUUID();
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);
        when(foodItemRepository.findDetailByIdAndRestaurantId(itemId, restaurantId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> menuService.getFoodItem(restaurantId, itemId));
    }

    @Test
    void getFoodItem_success_returnsDetail() {
        UUID itemId = UUID.randomUUID();
        when(restaurantRepository.existsById(restaurantId)).thenReturn(true);

        Restaurant restaurant = new Restaurant();
        restaurant.setId(restaurantId);
        restaurant.setName("Test");

        FoodItem item = new FoodItem();
        item.setId(itemId);
        item.setName("Fries");
        item.setPrice(new BigDecimal("179"));
        item.setAvailable(true);
        item.setRestaurant(restaurant);

        when(foodItemRepository.findDetailByIdAndRestaurantId(itemId, restaurantId))
                .thenReturn(Optional.of(item));

        FoodItemDetailResponse response = menuService.getFoodItem(restaurantId, itemId);
        assertEquals("Fries", response.name());
        assertEquals(restaurantId, response.restaurantId());
    }
}
