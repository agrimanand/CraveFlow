package com.craveflow.mapper;

import com.craveflow.dto.FoodItemResponse;
import com.craveflow.dto.MenuCategoryResponse;
import com.craveflow.dto.MenuResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MenuMapper {

    /** Label used to group available items that have no category assigned. */
    static final String UNCATEGORIZED_LABEL = "Other";

    private final FoodItemMapper foodItemMapper;

    public MenuMapper(FoodItemMapper foodItemMapper) {
        this.foodItemMapper = foodItemMapper;
    }

    /**
     * Groups the given items under the supplied categories.
     * Categories without matching items are omitted so clients never render empty sections.
     * Items with no category are appended under a trailing "Other" group.
     */
    public MenuResponse toMenuResponse(UUID restaurantId,
                                       List<FoodCategory> categories,
                                       List<FoodItem> items) {

        Map<UUID, List<FoodItem>> itemsByCategoryId = new LinkedHashMap<>();
        List<FoodItem> uncategorized = new ArrayList<>();

        for (FoodItem item : items) {
            FoodCategory category = item.getCategory();
            if (category == null) {
                uncategorized.add(item);
            } else {
                itemsByCategoryId
                        .computeIfAbsent(category.getId(), key -> new ArrayList<>())
                        .add(item);
            }
        }

        List<MenuCategoryResponse> categoryResponses = new ArrayList<>();

        categories.stream()
                .sorted(Comparator.comparingInt(FoodCategory::getDisplayOrder)
                        .thenComparing(FoodCategory::getName))
                .forEach(category -> {
                    List<FoodItem> categoryItems = itemsByCategoryId.get(category.getId());
                    if (categoryItems == null || categoryItems.isEmpty()) {
                        return;
                    }
                    categoryResponses.add(new MenuCategoryResponse(
                            category.getId(),
                            category.getName(),
                            category.getDescription(),
                            category.getImage(),
                            category.getDisplayOrder(),
                            toItemResponses(categoryItems)
                    ));
                });

        if (!uncategorized.isEmpty()) {
            categoryResponses.add(new MenuCategoryResponse(
                    null,
                    UNCATEGORIZED_LABEL,
                    null,
                    null,
                    Integer.MAX_VALUE,
                    toItemResponses(uncategorized)
            ));
        }

        int totalItems = categoryResponses.stream()
                .mapToInt(category -> category.items().size())
                .sum();

        return new MenuResponse(restaurantId, totalItems, categoryResponses);
    }

    /**
     * Groups search hits using only the categories present in the results,
     * so the response never advertises categories that matched nothing.
     */
    public MenuResponse toSearchResponse(UUID restaurantId, List<FoodItem> matchedItems) {
        Map<UUID, FoodCategory> distinctCategories = new LinkedHashMap<>();
        for (FoodItem item : matchedItems) {
            FoodCategory category = item.getCategory();
            if (category != null) {
                distinctCategories.putIfAbsent(category.getId(), category);
            }
        }
        return toMenuResponse(restaurantId, List.copyOf(distinctCategories.values()), matchedItems);
    }

    public MenuCategoryResponse toCategoryResponse(FoodCategory category, List<FoodItem> items) {
        return new MenuCategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getImage(),
                category.getDisplayOrder(),
                toItemResponses(items)
        );
    }

    private List<FoodItemResponse> toItemResponses(List<FoodItem> items) {
        return items.stream().map(foodItemMapper::toResponse).toList();
    }
}
