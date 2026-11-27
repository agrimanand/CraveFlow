package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.entity.Order;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import com.craveflow.service.CatalogSeederService;
import com.craveflow.service.OrderService;
import com.craveflow.service.RestaurantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'RESTAURANT_OWNER', 'RESTAURANT_ADMIN')")
@Tag(name = "Admin", description = "Platform administration, analytics, and control")
public class AdminController {

    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderMapper orderMapper;
    private final OrderService orderService;
    private final CatalogSeederService catalogSeederService;
    private final RestaurantService restaurantService;

    public AdminController(RestaurantRepository restaurantRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository,
                           DeliveryPartnerRepository deliveryPartnerRepository,
                           OrderMapper orderMapper,
                           OrderService orderService,
                           CatalogSeederService catalogSeederService,
                           RestaurantService restaurantService) {
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.deliveryPartnerRepository = deliveryPartnerRepository;
        this.orderMapper = orderMapper;
        this.orderService = orderService;
        this.catalogSeederService = catalogSeederService;
        this.restaurantService = restaurantService;
    }

    @Operation(summary = "Get platform metrics and recent orders")
    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<AdminDashboardResponseDto> getDashboard() {
        long totalRestaurants = restaurantRepository.count();
        long totalOrders = orderRepository.count();
        long totalUsers = userRepository.count();
        long totalDeliveryPartners = deliveryPartnerRepository.count();

        List<Order> recentOrdersList = orderRepository.findTop20ByOrderByPlacedAtDesc();

        BigDecimal totalRevenue = orderRepository.calculateTotalRevenue(OrderStatus.CANCELLED);

        List<OrderSummaryResponseDto> recentOrderDtos = recentOrdersList.stream()
                .map(orderMapper::toSummaryDto)
                .toList();

        AdminDashboardResponseDto response = new AdminDashboardResponseDto(
                totalRestaurants,
                totalOrders,
                totalUsers,
                totalDeliveryPartners,
                totalRevenue,
                recentOrderDtos
        );

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "List all customer orders across platform")
    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<PagedResponse<OrderSummaryResponseDto>> getAllOrders(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(orderService.getAllOrders(page, size));
    }

    @Operation(summary = "Update any order status as platform administrator")
    @PatchMapping("/orders/{orderId}/status")
    public ResponseEntity<OrderResponseDto> updateOrderStatus(
            Authentication authentication,
            @PathVariable UUID orderId,
            @RequestBody @Valid OrderStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(orderService.updateOrderStatus(authentication.getName(), orderId, request));
    }

    @Operation(summary = "Trigger idempotent catalog seeding for Shahbad Markanda")
    @PostMapping("/catalog/seed")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<CatalogSeedResultDto> seedCatalog() {
        return ResponseEntity.ok(catalogSeederService.seedCatalog());
    }

    @Operation(summary = "Toggle restaurant open status as platform administrator")
    @PatchMapping("/restaurants/{restaurantId}/status")
    public ResponseEntity<RestaurantDetailResponse> toggleRestaurantStatus(
            Authentication authentication,
            @PathVariable UUID restaurantId,
            @RequestParam boolean open
    ) {
        return ResponseEntity.ok(restaurantService.toggleRestaurantOpenStatus(authentication.getName(), restaurantId, open));
    }

    @Operation(summary = "Toggle food item availability as platform administrator")
    @PatchMapping("/restaurants/{restaurantId}/items/{itemId}/availability")
    public ResponseEntity<java.util.Map<String, Boolean>> toggleItemAvailability(
            Authentication authentication,
            @PathVariable UUID restaurantId,
            @PathVariable UUID itemId,
            @RequestParam boolean available
    ) {
        boolean result = restaurantService.toggleItemAvailability(authentication.getName(), restaurantId, itemId, available);
        return ResponseEntity.ok(java.util.Map.of("available", result));
    }

    @Operation(summary = "Get detailed dashboard metrics for a restaurant or entire platform")
    @GetMapping("/dashboard-stats")
    @Transactional(readOnly = true)
    public ResponseEntity<RestaurantDashboardStatsDto> getDashboardStats(
            Authentication authentication,
            @RequestParam(required = false) UUID restaurantId
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", authentication.getName()));

        boolean isSuperAdmin = user.getRole() == Role.ADMIN || user.getRole() == Role.SUPER_ADMIN;

        final UUID requestedRestaurantId = restaurantId;
        Restaurant targetRestaurant = null;
        UUID activeRestaurantId = null;

        if (requestedRestaurantId != null) {
            targetRestaurant = restaurantRepository.findById(requestedRestaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", requestedRestaurantId));
            if (!isSuperAdmin) {
                if (targetRestaurant.getOwner() == null || !targetRestaurant.getOwner().getId().equals(user.getId())) {
                    throw new AccessDeniedException("You are not authorized to view metrics for this restaurant.");
                }
            }
            activeRestaurantId = targetRestaurant.getId();
        } else if (!isSuperAdmin) {
            List<Restaurant> owned = restaurantRepository.findByOwnerId(user.getId());
            if (owned.isEmpty()) {
                throw new BadRequestException("No restaurant assigned to your account.");
            }
            targetRestaurant = owned.get(0);
            activeRestaurantId = targetRestaurant.getId();
        }

        Instant todayStart = LocalDate.now().atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();

        long totalOrders;
        long todayOrders;
        long placedOrders;
        long confirmedOrders;
        long preparingOrders;
        long readyForPickupOrders;
        long outForDeliveryOrders;
        long deliveredOrders;
        long cancelledOrders;
        BigDecimal totalRevenue;
        String restaurantName = targetRestaurant != null ? targetRestaurant.getName() : "All Platform Restaurants";
        UUID resId = targetRestaurant != null ? targetRestaurant.getId() : null;

        if (targetRestaurant != null) {
            totalOrders = orderRepository.countByRestaurantId(targetRestaurant.getId());
            todayOrders = orderRepository.countByRestaurantIdAndPlacedAtAfter(targetRestaurant.getId(), todayStart);
            placedOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.PLACED);
            confirmedOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.CONFIRMED);
            preparingOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.PREPARING);
            readyForPickupOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.READY_FOR_PICKUP);
            outForDeliveryOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.OUT_FOR_DELIVERY);
            deliveredOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.DELIVERED);
            cancelledOrders = orderRepository.countByRestaurantIdAndStatus(targetRestaurant.getId(), OrderStatus.CANCELLED);
            totalRevenue = orderRepository.calculateRestaurantRevenue(targetRestaurant.getId(), OrderStatus.CANCELLED);
        } else {
            totalOrders = orderRepository.count();
            todayOrders = orderRepository.countByPlacedAtAfter(todayStart);
            placedOrders = orderRepository.countByStatus(OrderStatus.PLACED);
            confirmedOrders = orderRepository.countByStatus(OrderStatus.CONFIRMED);
            preparingOrders = orderRepository.countByStatus(OrderStatus.PREPARING);
            readyForPickupOrders = orderRepository.countByStatus(OrderStatus.READY_FOR_PICKUP);
            outForDeliveryOrders = orderRepository.countByStatus(OrderStatus.OUT_FOR_DELIVERY);
            deliveredOrders = orderRepository.countByStatus(OrderStatus.DELIVERED);
            cancelledOrders = orderRepository.countByStatus(OrderStatus.CANCELLED);
            totalRevenue = orderRepository.calculateTotalRevenue(OrderStatus.CANCELLED);
        }

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        RestaurantDashboardStatsDto dto = new RestaurantDashboardStatsDto(
                totalOrders,
                todayOrders,
                placedOrders,
                confirmedOrders,
                preparingOrders,
                readyForPickupOrders,
                outForDeliveryOrders,
                deliveredOrders,
                cancelledOrders,
                totalRevenue,
                resId,
                restaurantName
        );

        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Get detailed orders list with filter and search capabilities")
    @GetMapping("/orders-detailed")
    @Transactional(readOnly = true)
    public ResponseEntity<PagedResponse<OrderResponseDto>> getOrdersDetailed(
            Authentication authentication,
            @RequestParam(required = false) UUID restaurantId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", authentication.getName()));

        boolean isSuperAdmin = user.getRole() == Role.ADMIN || user.getRole() == Role.SUPER_ADMIN;

        final UUID requestedRestaurantId = restaurantId;
        UUID targetRestaurantId = null;

        if (requestedRestaurantId != null) {
            if (!isSuperAdmin) {
                Restaurant r = restaurantRepository.findById(requestedRestaurantId)
                        .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", requestedRestaurantId));
                if (r.getOwner() == null || !r.getOwner().getId().equals(user.getId())) {
                    throw new AccessDeniedException("Unauthorized access to restaurant orders.");
                }
            }
            targetRestaurantId = requestedRestaurantId;
        } else if (!isSuperAdmin) {
            List<Restaurant> owned = restaurantRepository.findByOwnerId(user.getId());
            if (owned.isEmpty()) {
                throw new BadRequestException("No restaurant assigned to your account.");
            }
            targetRestaurantId = owned.get(0).getId();
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Order> orderPage;

        if (targetRestaurantId != null) {
            if (status != null) {
                orderPage = orderRepository.findByRestaurantIdAndStatusDetailed(targetRestaurantId, status, pageable);
            } else {
                orderPage = orderRepository.findByRestaurantIdDetailed(targetRestaurantId, pageable);
            }
        } else {
            if (status != null) {
                orderPage = orderRepository.findAllByStatusDetailed(status, pageable);
            } else {
                orderPage = orderRepository.findAllDetailed(pageable);
            }
        }

        List<OrderResponseDto> dtos = orderPage.getContent().stream()
                .filter(o -> {
                    if (query == null || query.isBlank()) return true;
                    String q = query.trim().toLowerCase();
                    boolean matchId = o.getId().toString().toLowerCase().contains(q);
                    boolean matchUser = o.getUser() != null && (
                            o.getUser().getName().toLowerCase().contains(q) ||
                            (o.getUser().getPhone() != null && o.getUser().getPhone().contains(q))
                    );
                    boolean matchItems = o.getItems() != null && o.getItems().stream()
                            .anyMatch(i -> i.getFoodItem() != null && i.getFoodItem().getName().toLowerCase().contains(q));
                    return matchId || matchUser || matchItems;
                })
                .map(orderMapper::toResponseDto)
                .toList();

        PagedResponse<OrderResponseDto> response = new PagedResponse<>(
                dtos,
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages(),
                orderPage.isLast()
        );

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get list of accessible restaurants for switcher")
    @GetMapping("/restaurants/summary")
    @Transactional(readOnly = true)
    public ResponseEntity<List<RestaurantSummaryDto>> getAccessibleRestaurants(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", authentication.getName()));

        List<Restaurant> restaurants;
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.SUPER_ADMIN) {
            restaurants = restaurantRepository.findAll();
        } else {
            restaurants = restaurantRepository.findByOwnerId(user.getId());
        }

        List<RestaurantSummaryDto> summaryList = restaurants.stream()
                .map(r -> new RestaurantSummaryDto(
                        r.getId(),
                        r.getName(),
                        r.getAddress(),
                        r.isOpen(),
                        r.isActive(),
                        r.getOwner() != null ? r.getOwner().getEmail() : null
                ))
                .toList();

        return ResponseEntity.ok(summaryList);
    }

    @Operation(summary = "Assign a role to a user (Super Admin only)")
    @PostMapping("/users/{userId}/assign-role")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    @Transactional
    public ResponseEntity<UserProfileResponseDto> assignRole(
            @PathVariable UUID userId,
            @RequestBody Map<String, String> body
    ) {
        String roleStr = body.get("role");
        if (roleStr == null || roleStr.isBlank()) {
            throw new BadRequestException("Role is required.");
        }

        Role newRole;
        try {
            newRole = Role.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + roleStr);
        }

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        targetUser.setRole(newRole);
        User saved = userRepository.save(targetUser);

        return ResponseEntity.ok(new UserProfileResponseDto(
                saved.getId(),
                saved.getName(),
                saved.getEmail(),
                saved.getPhone(),
                saved.getRole().name(),
                saved.getProfileImage()
        ));
    }
}
