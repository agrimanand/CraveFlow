package com.craveflow.controller;

import com.craveflow.dto.CreateReviewRequest;
import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.dto.UpdateReviewRequest;
import com.craveflow.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@Tag(name = "Reviews", description = "Customer review and rating endpoints")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "Create review for delivered order", description = "Submits a rating and optional review comment for a completed order")
    @ApiResponse(responseCode = "201", description = "Review submitted successfully")
    @ApiResponse(responseCode = "400", description = "Order not delivered, unauthorized, or duplicate review")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @PostMapping("/reviews")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<ReviewResponseDto> createReview(
            Authentication authentication,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        ReviewResponseDto response = reviewService.createReview(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Get restaurant reviews", description = "Returns paginated reviews for a restaurant sorted by newest first")
    @ApiResponse(responseCode = "200", description = "Restaurant reviews")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @GetMapping("/restaurants/{restaurantId}/reviews")
    public ResponseEntity<PagedResponse<ReviewResponseDto>> getRestaurantReviews(
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId,
            @Parameter(description = "Zero-based page index (>= 0)") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of items per page (1–100)") @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PagedResponse<ReviewResponseDto> response = reviewService.getRestaurantReviews(restaurantId, page, size);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update review", description = "Updates rating and comment of a review authored by the authenticated customer")
    @ApiResponse(responseCode = "200", description = "Review updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid rating or unauthorized update")
    @ApiResponse(responseCode = "404", description = "Review not found")
    @RequestMapping(value = "/reviews/{id}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<ReviewResponseDto> updateReview(
            Authentication authentication,
            @Parameter(description = "Review UUID") @PathVariable UUID id,
            @Valid @RequestBody UpdateReviewRequest request
    ) {
        ReviewResponseDto response = reviewService.updateReview(authentication.getName(), id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete review", description = "Deletes a review if called by review author or admin")
    @ApiResponse(responseCode = "204", description = "Review deleted successfully")
    @ApiResponse(responseCode = "400", description = "Unauthorized deletion")
    @ApiResponse(responseCode = "404", description = "Review not found")
    @DeleteMapping("/reviews/{id}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(
            Authentication authentication,
            @Parameter(description = "Review UUID") @PathVariable UUID id
    ) {
        reviewService.deleteReview(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
