package com.craveflow.controller;

import com.craveflow.dto.AddToCartRequest;
import com.craveflow.dto.CartResponse;
import com.craveflow.dto.UpdateCartItemRequest;
import com.craveflow.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/cart")
@Tag(name = "Cart", description = "Customer shopping cart management")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @Operation(summary = "Get current cart", description = "Returns the authenticated customer's cart with items and total")
    @ApiResponse(responseCode = "200", description = "Current cart state")
    @GetMapping
    public ResponseEntity<CartResponse> getCart(Authentication authentication) {
        return ResponseEntity.ok(cartService.getCart(authentication.getName()));
    }

    @Operation(summary = "Add item to cart", description = "Adds a food item to the cart. Clears cart if switching restaurants.")
    @ApiResponse(responseCode = "200", description = "Updated cart")
    @ApiResponse(responseCode = "400", description = "Item unavailable or invalid quantity")
    @ApiResponse(responseCode = "404", description = "Food item not found")
    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(Authentication authentication,
                                                @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.ok(cartService.addItem(authentication.getName(), request));
    }

    @Operation(summary = "Update item quantity", description = "Changes the quantity of an existing cart item")
    @ApiResponse(responseCode = "200", description = "Updated cart")
    @ApiResponse(responseCode = "404", description = "Cart item not found")
    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateItem(Authentication authentication,
                                                   @PathVariable UUID itemId,
                                                   @Valid @RequestBody UpdateCartItemRequest request) {
        return ResponseEntity.ok(cartService.updateItemQuantity(authentication.getName(), itemId, request));
    }

    @Operation(summary = "Remove item from cart", description = "Removes a single item from the cart")
    @ApiResponse(responseCode = "200", description = "Updated cart")
    @ApiResponse(responseCode = "404", description = "Cart item not found")
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeItem(Authentication authentication,
                                                   @PathVariable UUID itemId) {
        return ResponseEntity.ok(cartService.removeItem(authentication.getName(), itemId));
    }

    @Operation(summary = "Clear cart", description = "Removes all items from the cart")
    @ApiResponse(responseCode = "204", description = "Cart cleared")
    @DeleteMapping
    public ResponseEntity<Void> clearCart(Authentication authentication) {
        cartService.clearCart(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
