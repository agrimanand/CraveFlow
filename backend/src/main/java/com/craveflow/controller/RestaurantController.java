package com.craveflow.controller;

import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.service.RestaurantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/restaurants")
@Tag(name = "Restaurants", description = "Restaurant discovery and detail endpoints")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @Operation(
            summary = "List restaurants",
            description = "Returns a paginated list of active restaurants with optional filters and sorting"
    )
    @ApiResponse(responseCode = "200", description = "Paginated restaurant list")
    @ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    @GetMapping
    public ResponseEntity<PagedResponse<RestaurantResponse>> getRestaurants(
            @Parameter(description = "Search query (optional)")
            @RequestParam(required = false) String query,

            @Parameter(description = "Zero-based page index (>= 0)")
            @RequestParam(defaultValue = "0") @Min(0) int page,

            @Parameter(description = "Number of items per page (1–100)")
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size,

            @Parameter(description = "Sort strategy: recommended, rating, fastest, nearest, price, newest")
            @RequestParam(required = false) String sort,

            @Parameter(description = "Minimum rating filter (e.g. 4.5)")
            @RequestParam(required = false) BigDecimal rating,

            @Parameter(description = "Maximum delivery time in minutes")
            @RequestParam(required = false) Integer maxDeliveryTime,

            @Parameter(description = "Price range filter (e.g. $$)")
            @RequestParam(required = false) String priceRange,

            @Parameter(description = "If true, return only currently open restaurants")
            @RequestParam(required = false) Boolean openNow,

            @Parameter(description = "Cuisine / category filter, e.g. 'Burgers', 'Asian', 'Indian'")
            @RequestParam(required = false) String cuisine,

            @Parameter(description = "Filter restaurants having vegetarian items")
            @RequestParam(required = false) Boolean vegetarianOnly,

            @Parameter(description = "Shahbad Markanda locality filter (e.g. 'Model Town', 'Ladwa Road')")
            @RequestParam(required = false) String locality,

            @Parameter(description = "User's current latitude for distance calculation")
            @RequestParam(required = false) Double userLat,

            @Parameter(description = "User's current longitude for distance calculation")
            @RequestParam(required = false) Double userLng
    ) {
        PagedResponse<RestaurantResponse> response;
        if (locality != null && !locality.isBlank()) {
            response = restaurantService.getRestaurants(
                    query, page, size, sort, rating, maxDeliveryTime, priceRange, openNow, cuisine, vegetarianOnly, locality, userLat, userLng
            );
        } else {
            response = restaurantService.getRestaurants(
                    query, page, size, sort, rating, maxDeliveryTime, priceRange, openNow, cuisine, vegetarianOnly, userLat, userLng
            );
        }
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Search restaurants",
            description = "Case-insensitive search across restaurant name, description, and category names"
    )
    @ApiResponse(responseCode = "200", description = "Matching restaurants (paginated)")
    @ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    @GetMapping("/search")
    public ResponseEntity<PagedResponse<RestaurantResponse>> searchRestaurants(
            @Parameter(description = "Search query (min 1 character)", required = true)
            @RequestParam String query,

            @Parameter(description = "Zero-based page index (>= 0)")
            @RequestParam(defaultValue = "0") @Min(0) int page,

            @Parameter(description = "Number of items per page (1–100)")
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size
    ) {
        PagedResponse<RestaurantResponse> response = restaurantService.searchRestaurants(query, page, size);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get current restaurant owner's restaurant", description = "Returns restaurant owned by authenticated user")
    @GetMapping("/me")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<RestaurantDetailResponse> getMyRestaurant(Authentication authentication) {
        return ResponseEntity.ok(restaurantService.getMyRestaurant(authentication.getName()));
    }

    @Operation(summary = "Toggle food item availability", description = "Allows restaurant owner or admin to toggle menu item in-stock status")
    @PatchMapping("/{restaurantId}/items/{itemId}/availability")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<java.util.Map<String, Boolean>> toggleItemAvailability(
            Authentication authentication,
            @PathVariable UUID restaurantId,
            @PathVariable UUID itemId,
            @RequestParam boolean available
    ) {
        boolean result = restaurantService.toggleItemAvailability(authentication.getName(), restaurantId, itemId, available);
        return ResponseEntity.ok(java.util.Map.of("available", result));
    }

    @Operation(summary = "Toggle restaurant open status", description = "Allows restaurant owner or admin to toggle restaurant open/close status")
    @PatchMapping("/{restaurantId}/status")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<RestaurantDetailResponse> toggleRestaurantOpenStatus(
            Authentication authentication,
            @PathVariable UUID restaurantId,
            @RequestParam boolean open
    ) {
        return ResponseEntity.ok(restaurantService.toggleRestaurantOpenStatus(authentication.getName(), restaurantId, open));
    }

    @Operation(summary = "Get restaurant details", description = "Returns full detail for a single restaurant by ID")
    @ApiResponse(responseCode = "200", description = "Restaurant detail")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @ApiResponse(responseCode = "400", description = "Invalid UUID format")
    @GetMapping("/{id}")
    public ResponseEntity<RestaurantDetailResponse> getRestaurantById(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID id) {
        RestaurantDetailResponse response = restaurantService.getRestaurantById(id);
        return ResponseEntity.ok(response);
    }
}
