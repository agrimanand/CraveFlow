package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.service.CouponService;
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
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@Tag(name = "Coupons", description = "Coupon management and validation endpoints")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    // ── Admin endpoints ────────────────────────────────────────────────────

    @Operation(summary = "Create coupon", description = "Creates a new coupon (Admin only)")
    @ApiResponse(responseCode = "201", description = "Coupon created successfully")
    @ApiResponse(responseCode = "400", description = "Invalid input or duplicate coupon code")
    @PostMapping("/admin/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponResponseDto> createCoupon(
            @Valid @RequestBody CreateCouponRequest request
    ) {
        CouponResponseDto response = couponService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Get all coupons (paginated)", description = "Returns all coupons with pagination (Admin only)")
    @ApiResponse(responseCode = "200", description = "Paginated coupon list")
    @GetMapping("/admin/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagedResponse<CouponResponseDto>> getAllCoupons(
            @Parameter(description = "Zero-based page index (>= 0)") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of items per page (1–100)") @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PagedResponse<CouponResponseDto> response = couponService.getAllCoupons(page, size);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get coupon by ID", description = "Retrieves a specific coupon by its UUID (Admin only)")
    @ApiResponse(responseCode = "200", description = "Coupon details")
    @ApiResponse(responseCode = "404", description = "Coupon not found")
    @GetMapping("/admin/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponResponseDto> getCouponById(
            @Parameter(description = "Coupon UUID") @PathVariable UUID id
    ) {
        CouponResponseDto response = couponService.getCouponById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update coupon", description = "Updates an existing coupon's details (Admin only)")
    @ApiResponse(responseCode = "200", description = "Coupon updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid input")
    @ApiResponse(responseCode = "404", description = "Coupon not found")
    @RequestMapping(value = "/admin/coupons/{id}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponResponseDto> updateCoupon(
            @Parameter(description = "Coupon UUID") @PathVariable UUID id,
            @Valid @RequestBody UpdateCouponRequest request
    ) {
        CouponResponseDto response = couponService.updateCoupon(id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Deactivate coupon", description = "Deactivates a coupon so it can no longer be used (Admin only)")
    @ApiResponse(responseCode = "204", description = "Coupon deactivated successfully")
    @ApiResponse(responseCode = "400", description = "Coupon already deactivated")
    @ApiResponse(responseCode = "404", description = "Coupon not found")
    @DeleteMapping("/admin/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateCoupon(
            @Parameter(description = "Coupon UUID") @PathVariable UUID id
    ) {
        couponService.deactivateCoupon(id);
        return ResponseEntity.noContent().build();
    }

    // ── Customer-facing endpoints ──────────────────────────────────────────

    @Operation(summary = "Get active coupons", description = "Returns all currently active and valid coupons available to customers")
    @ApiResponse(responseCode = "200", description = "List of active coupons")
    @GetMapping("/coupons/active")
    public ResponseEntity<List<CouponResponseDto>> getActiveCoupons() {
        List<CouponResponseDto> response = couponService.getActiveCoupons();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Validate coupon", description = "Validates a coupon code against a given order amount and returns the discount")
    @ApiResponse(responseCode = "200", description = "Validation result with calculated discount")
    @GetMapping("/coupons/validate")
    public ResponseEntity<CouponValidationResponseDto> validateCoupon(
            @Parameter(description = "Coupon code") @RequestParam String code,
            @Parameter(description = "Order amount") @RequestParam BigDecimal orderAmount
    ) {
        CouponValidationResponseDto response = couponService.validateCoupon(code, orderAmount);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get coupon by code", description = "Retrieves coupon details by its code")
    @ApiResponse(responseCode = "200", description = "Coupon details")
    @ApiResponse(responseCode = "404", description = "Coupon not found")
    @GetMapping("/coupons/{code}")
    public ResponseEntity<CouponResponseDto> getCouponByCode(
            @Parameter(description = "Coupon code") @PathVariable String code
    ) {
        CouponResponseDto response = couponService.getCouponByCode(code);
        return ResponseEntity.ok(response);
    }
}
