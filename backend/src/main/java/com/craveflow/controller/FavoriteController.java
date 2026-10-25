package com.craveflow.controller;

import com.craveflow.dto.FavoriteResponseDto;
import com.craveflow.service.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/favorites")
@Tag(name = "Favorites", description = "Customer favorite restaurant endpoints")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Operation(summary = "Add restaurant to favorites",
            description = "Adds a restaurant to the authenticated customer's favorites list")
    @ApiResponse(responseCode = "201", description = "Restaurant added to favorites")
    @ApiResponse(responseCode = "400", description = "Already favorited or restaurant inactive")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @PostMapping("/{restaurantId}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<FavoriteResponseDto> addFavorite(
            Authentication authentication,
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId
    ) {
        FavoriteResponseDto response = favoriteService.addFavorite(authentication.getName(), restaurantId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Remove restaurant from favorites",
            description = "Removes a restaurant from the authenticated customer's favorites list")
    @ApiResponse(responseCode = "204", description = "Restaurant removed from favorites")
    @ApiResponse(responseCode = "404", description = "Favorite not found")
    @DeleteMapping("/{restaurantId}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<Void> removeFavorite(
            Authentication authentication,
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId
    ) {
        favoriteService.removeFavorite(authentication.getName(), restaurantId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Get all favorites",
            description = "Returns all favorite restaurants for the authenticated customer")
    @ApiResponse(responseCode = "200", description = "List of favorite restaurants")
    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<List<FavoriteResponseDto>> getUserFavorites(
            Authentication authentication
    ) {
        List<FavoriteResponseDto> response = favoriteService.getUserFavorites(authentication.getName());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Check if restaurant is favorited",
            description = "Returns whether the authenticated customer has favorited a specific restaurant")
    @ApiResponse(responseCode = "200", description = "Favorite status")
    @GetMapping("/{restaurantId}/status")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, Boolean>> isFavorite(
            Authentication authentication,
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId
    ) {
        boolean favorited = favoriteService.isFavorite(authentication.getName(), restaurantId);
        return ResponseEntity.ok(Map.of("isFavorite", favorited));
    }

    @Operation(summary = "Toggle favorite",
            description = "Adds restaurant to favorites if not favorited, removes if already favorited. Returns the favorite if added, or 204 if removed.")
    @ApiResponse(responseCode = "201", description = "Restaurant added to favorites")
    @ApiResponse(responseCode = "204", description = "Restaurant removed from favorites")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @PostMapping("/{restaurantId}/toggle")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<FavoriteResponseDto> toggleFavorite(
            Authentication authentication,
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId
    ) {
        FavoriteResponseDto result = favoriteService.toggleFavorite(authentication.getName(), restaurantId);
        if (result == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }
}
