package com.craveflow.controller;

import com.craveflow.dto.CatalogSeedResultDto;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.RestaurantCategoryRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.service.CatalogSeederService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/catalog")
@RequiredArgsConstructor
@Tag(name = "Catalog Management", description = "Endpoints for catalog seeding and status inspection")
public class CatalogController {

    private final CatalogSeederService catalogSeederService;
    private final RestaurantRepository restaurantRepository;
    private final FoodItemRepository foodItemRepository;
    private final RestaurantCategoryRepository restaurantCategoryRepository;

    @Operation(summary = "Get catalog count status", description = "Returns live counts of restaurants, categories and menu items")
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getCatalogStatus() {
        return ResponseEntity.ok(Map.of(
                "restaurants", restaurantRepository.count(),
                "categories", restaurantCategoryRepository.count(),
                "foodItems", foodItemRepository.count()
        ));
    }

    @Operation(summary = "Trigger idempotent catalog seed", description = "Seeds all 18 demo restaurants and ~500 menu items safely")
    @PostMapping("/seed")
    public ResponseEntity<CatalogSeedResultDto> seedCatalog() {
        CatalogSeedResultDto result = catalogSeederService.seedCatalog();
        return ResponseEntity.ok(result);
    }
}
