package com.craveflow.service;

import com.craveflow.dto.FoodItemDetailResponse;
import com.craveflow.dto.MenuCategoryResponse;
import com.craveflow.dto.MenuResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.FoodItemMapper;
import com.craveflow.mapper.MenuMapper;
import com.craveflow.repository.FoodCategoryRepository;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class MenuService {

    private final RestaurantRepository restaurantRepository;
    private final FoodCategoryRepository foodCategoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final MenuMapper menuMapper;
    private final FoodItemMapper foodItemMapper;

    public MenuService(RestaurantRepository restaurantRepository,
                       FoodCategoryRepository foodCategoryRepository,
                       FoodItemRepository foodItemRepository,
                       MenuMapper menuMapper,
                       FoodItemMapper foodItemMapper) {
        this.restaurantRepository = restaurantRepository;
        this.foodCategoryRepository = foodCategoryRepository;
        this.foodItemRepository = foodItemRepository;
        this.menuMapper = menuMapper;
        this.foodItemMapper = foodItemMapper;
    }

    /** Full menu for a restaurant: two queries total, regardless of item count. */
    public MenuResponse getMenu(UUID restaurantId) {
        requireRestaurant(restaurantId);

        List<FoodCategory> categories =
                foodCategoryRepository.findByRestaurantIdOrderByDisplayOrderAsc(restaurantId);
        List<FoodItem> items =
                foodItemRepository.findAvailableWithCategoryByRestaurantId(restaurantId);

        return menuMapper.toMenuResponse(restaurantId, categories, items);
    }

    public MenuResponse searchMenu(UUID restaurantId, String query) {
        requireRestaurant(restaurantId);

        if (query == null || query.isBlank()) {
            throw new BadRequestException("Search query must not be blank.");
        }

        List<FoodItem> matches =
                foodItemRepository.searchAvailableByRestaurantId(restaurantId, query.trim());

        return menuMapper.toSearchResponse(restaurantId, matches);
    }

    public MenuCategoryResponse getCategoryItems(UUID restaurantId, UUID categoryId) {
        requireRestaurant(restaurantId);

        // Scoped lookup: a category owned by a different restaurant resolves to 404.
        FoodCategory category = foodCategoryRepository
                .findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Food category not found with id: %s for restaurant: %s"
                                .formatted(categoryId, restaurantId)));

        List<FoodItem> items = foodItemRepository
                .findByCategoryIdAndRestaurantIdAndIsAvailableTrueOrderByNameAsc(categoryId, restaurantId);

        return menuMapper.toCategoryResponse(category, items);
    }

    public FoodItemDetailResponse getFoodItem(UUID restaurantId, UUID itemId) {
        requireRestaurant(restaurantId);

        // Scoped lookup: an item owned by a different restaurant resolves to 404.
        FoodItem item = foodItemRepository
                .findDetailByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Food item not found with id: %s for restaurant: %s"
                                .formatted(itemId, restaurantId)));

        return foodItemMapper.toDetailResponse(item);
    }

    private void requireRestaurant(UUID restaurantId) {
        if (!restaurantRepository.existsById(restaurantId)) {
            throw new ResourceNotFoundException("Restaurant", "id", restaurantId);
        }
    }
}
