package com.craveflow.mapper;

import com.craveflow.dto.CustomizationResponse;
import com.craveflow.dto.FoodItemDetailResponse;
import com.craveflow.dto.FoodItemResponse;
import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
public class FoodItemMapper {

    private static final TypeReference<List<CustomizationResponse>> CUSTOMIZATIONS_TYPE =
            new TypeReference<>() {
            };

    private final ObjectMapper objectMapper;

    public FoodItemMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FoodItemResponse toResponse(FoodItem item) {
        return new FoodItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getImage(),
                item.getPrice(),
                item.isVegetarian(),
                item.isBestseller(),
                item.getRating(),
                item.isAvailable()
        );
    }

    public FoodItemDetailResponse toDetailResponse(FoodItem item) {
        FoodCategory category = item.getCategory();

        return new FoodItemDetailResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getImage(),
                item.getPrice(),
                item.isVegetarian(),
                item.isBestseller(),
                item.getRating(),
                item.isAvailable(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                item.getRestaurant().getId(),
                item.getRestaurant().getName(),
                parseIngredients(item.getIngredients()),
                parseCustomizations(item.getCustomizationsJson(), item.getId())
        );
    }

    private List<String> parseIngredients(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }

    private List<CustomizationResponse> parseCustomizations(String json, Object itemId) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<CustomizationResponse> parsed = objectMapper.readValue(json, CUSTOMIZATIONS_TYPE);
            return parsed != null ? parsed : List.of();
        } catch (Exception ex) {
            // Malformed stored JSON must not fail the whole request.
            log.warn("Unable to parse customizations for food item {}: {}", itemId, ex.getMessage());
            return List.of();
        }
    }
}
