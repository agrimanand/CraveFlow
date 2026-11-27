package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.Cart;
import com.craveflow.entity.CartItem;
import com.craveflow.entity.FoodItem;
import com.craveflow.entity.User;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.repository.CartItemRepository;
import com.craveflow.repository.CartRepository;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final FoodItemRepository foodItemRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       FoodItemRepository foodItemRepository,
                       UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.foodItemRepository = foodItemRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(String userEmail) {
        Cart cart = getOrCreateCart(userEmail);
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(String userEmail, AddToCartRequest request) {
        if (request == null || request.foodItemId() == null) {
            throw new BadRequestException("Food item ID is required.");
        }
        if (request.quantity() <= 0) {
            throw new BadRequestException("Quantity must be greater than zero.");
        }

        FoodItem foodItem = foodItemRepository.findById(request.foodItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Food item", "id", request.foodItemId()));

        if (!foodItem.isAvailable()) {
            throw new BadRequestException("This food item is currently unavailable.");
        }

        Cart cart = getOrCreateCart(userEmail);

        // If cart has items from a different restaurant, clear it
        if (cart.getRestaurant() != null
                && !cart.getRestaurant().getId().equals(foodItem.getRestaurant().getId())) {
            cart.getItems().clear();
        }
        cart.setRestaurant(foodItem.getRestaurant());

        int addQty = Math.min(99, Math.max(1, request.quantity()));

        // Check if item already in cart
        CartItem existing = cart.getItems().stream()
                .filter(ci -> ci.getFoodItem().getId().equals(foodItem.getId()))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(Math.min(99, existing.getQuantity() + addQty));
            existing.setUnitPrice(foodItem.getPrice());
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .foodItem(foodItem)
                    .quantity(addQty)
                    .unitPrice(foodItem.getPrice())
                    .build();
            cart.getItems().add(newItem);
        }

        cartRepository.save(cart);
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(String userEmail, UUID cartItemId, UpdateCartItemRequest request) {
        if (request == null || request.quantity() <= 0) {
            return removeItem(userEmail, cartItemId);
        }

        Cart cart = getOrCreateCart(userEmail);

        CartItem item = cart.getItems().stream()
                .filter(ci -> ci.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", cartItemId));

        int newQty = Math.min(99, request.quantity());
        item.setQuantity(newQty);
        if (item.getFoodItem() != null && item.getFoodItem().getPrice() != null) {
            item.setUnitPrice(item.getFoodItem().getPrice());
        }

        cartRepository.save(cart);
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(String userEmail, UUID cartItemId) {
        Cart cart = getOrCreateCart(userEmail);

        boolean removed = cart.getItems().removeIf(ci -> ci.getId().equals(cartItemId));
        if (!removed) {
            throw new ResourceNotFoundException("Cart item", "id", cartItemId);
        }

        if (cart.getItems().isEmpty()) {
            cart.setRestaurant(null);
        }

        cartRepository.save(cart);
        return toCartResponse(cart);
    }

    @Transactional
    public void clearCart(String userEmail) {
        Cart cart = getOrCreateCart(userEmail);
        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.save(cart);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private Cart getOrCreateCart(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return cartRepository.findByUserIdWithItems(user.getId())
                .orElseGet(() -> cartRepository.save(Cart.builder().user(user).build()));
    }

    private CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(this::toCartItemResponse)
                .toList();

        BigDecimal total = itemResponses.stream()
                .map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(
                cart.getId(),
                cart.getRestaurant() != null ? cart.getRestaurant().getId() : null,
                cart.getRestaurant() != null ? cart.getRestaurant().getName() : null,
                itemResponses,
                total
        );
    }

    private CartItemResponse toCartItemResponse(CartItem item) {
        FoodItem food = item.getFoodItem();
        return new CartItemResponse(
                item.getId(),
                food.getId(),
                food.getName(),
                food.getImage(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())).setScale(2, RoundingMode.HALF_UP)
        );
    }
}
