package com.craveflow.controller;

import com.craveflow.dto.FoodItemDetailResponse;
import com.craveflow.dto.MenuCategoryResponse;
import com.craveflow.dto.MenuResponse;
import com.craveflow.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/restaurants/{restaurantId}/menu")
@Tag(name = "Menu", description = "Restaurant menu browsing and search")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @Operation(
            summary = "Get restaurant menu",
            description = "Returns the full menu grouped by category, excluding unavailable items and empty categories"
    )
    @ApiResponse(responseCode = "200", description = "Menu with categories and items")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @GetMapping
    public ResponseEntity<MenuResponse> getMenu(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId) {
        return ResponseEntity.ok(menuService.getMenu(restaurantId));
    }

    @Operation(
            summary = "Search menu items",
            description = "Case-insensitive search across item name, description, and category name within a single restaurant"
    )
    @ApiResponse(responseCode = "200", description = "Matching items grouped by category")
    @ApiResponse(responseCode = "400", description = "Blank or missing query parameter")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @GetMapping("/search")
    public ResponseEntity<MenuResponse> searchMenu(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId,
            @Parameter(description = "Search term (min 1 non-blank character)", required = true) @RequestParam String query) {
        return ResponseEntity.ok(menuService.searchMenu(restaurantId, query));
    }

    @Operation(
            summary = "Get items by category",
            description = "Returns available food items belonging to a specific menu category"
    )
    @ApiResponse(responseCode = "200", description = "Category with its items")
    @ApiResponse(responseCode = "404", description = "Restaurant or category not found")
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<MenuCategoryResponse> getCategoryItems(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId,
            @Parameter(description = "Food category UUID") @PathVariable UUID categoryId) {
        return ResponseEntity.ok(menuService.getCategoryItems(restaurantId, categoryId));
    }

    @Operation(
            summary = "Get food item detail",
            description = "Returns full detail for a single menu item including ingredients, customizations, and category context"
    )
    @ApiResponse(responseCode = "200", description = "Food item detail")
    @ApiResponse(responseCode = "404", description = "Restaurant or item not found (item must belong to the specified restaurant)")
    @ApiResponse(responseCode = "400", description = "Invalid UUID format")
    @GetMapping("/items/{itemId}")
    public ResponseEntity<FoodItemDetailResponse> getFoodItem(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId,
            @Parameter(description = "Food item UUID") @PathVariable UUID itemId) {
        return ResponseEntity.ok(menuService.getFoodItem(restaurantId, itemId));
    }
}
