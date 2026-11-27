package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.enums.OrderStatus;
import com.craveflow.service.OrderService;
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
@RequestMapping("/orders")
@Tag(name = "Orders", description = "Order placement and management endpoints")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "Place a new order", description = "Creates an order from the authenticated customer's current cart and clears the cart")
    @ApiResponse(responseCode = "201", description = "Order placed successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request, empty cart, inactive restaurant or closed")
    @ApiResponse(responseCode = "404", description = "Address or restaurant not found")
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponseDto> placeOrder(
            Authentication authentication,
            @Valid @RequestBody PlaceOrderRequest request
    ) {
        OrderResponseDto response = orderService.placeOrder(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Calculate itemized bill", description = "Recalculates food subtotal, delivery fee, taxes, discount, and total for the user's cart")
    @ApiResponse(responseCode = "200", description = "Itemized bill calculation")
    @ApiResponse(responseCode = "400", description = "Empty cart or invalid coupon")
    @PostMapping("/calculate-bill")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BillSummaryDto> calculateBill(
            Authentication authentication,
            @RequestBody(required = false) CalculateBillRequest request
    ) {
        BillSummaryDto bill = orderService.calculateBill(authentication.getName(), request);
        return ResponseEntity.ok(bill);
    }

    @Operation(summary = "Get customer order history", description = "Returns paginated list of orders placed by the authenticated customer")
    @ApiResponse(responseCode = "200", description = "Customer order history")
    @ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<PagedResponse<OrderSummaryResponseDto>> getCustomerOrders(
            Authentication authentication,
            @Parameter(description = "Zero-based page index (>= 0)")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of items per page (1–100)")
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PagedResponse<OrderSummaryResponseDto> response = orderService.getCustomerOrders(
                authentication.getName(), page, size
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get order details", description = "Returns full details for a specific order if the caller is authorized")
    @ApiResponse(responseCode = "200", description = "Order details")
    @ApiResponse(responseCode = "400", description = "Unauthorized order access or invalid UUID")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDto> getOrderById(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID id
    ) {
        OrderResponseDto response = orderService.getOrderById(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get restaurant orders", description = "Returns paginated orders for a restaurant. Caller must be the restaurant owner or admin.")
    @ApiResponse(responseCode = "200", description = "Restaurant order list")
    @ApiResponse(responseCode = "400", description = "Forbidden access or invalid pagination parameters")
    @ApiResponse(responseCode = "404", description = "Restaurant not found")
    @GetMapping("/restaurant/{restaurantId}")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<PagedResponse<OrderSummaryResponseDto>> getRestaurantOrders(
            Authentication authentication,
            @Parameter(description = "Restaurant UUID") @PathVariable UUID restaurantId,
            @Parameter(description = "Optional filter by order status") @RequestParam(required = false) OrderStatus status,
            @Parameter(description = "Zero-based page index (>= 0)") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of items per page (1–100)") @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PagedResponse<OrderSummaryResponseDto> response = orderService.getRestaurantOrders(
                authentication.getName(), restaurantId, status, page, size
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update order status", description = "Updates order status following valid lifecycle transitions. Caller must be restaurant owner/admin, platform admin, or assigned delivery partner.")
    @ApiResponse(responseCode = "200", description = "Order status updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid status transition or unauthorized update")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('RESTAURANT_ADMIN') or hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('DELIVERY_PARTNER')")
    public ResponseEntity<OrderResponseDto> updateOrderStatus(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID id,
            @Valid @RequestBody OrderStatusUpdateRequest request
    ) {
        OrderResponseDto response = orderService.updateOrderStatus(authentication.getName(), id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Cancel an order", description = "Cancels an order if permitted by the current order status lifecycle")
    @ApiResponse(responseCode = "200", description = "Order cancelled successfully")
    @ApiResponse(responseCode = "400", description = "Cannot cancel order or unauthorized")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponseDto> cancelOrder(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID id
    ) {
        OrderResponseDto response = orderService.cancelOrder(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }
}
