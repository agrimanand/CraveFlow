package com.craveflow.controller;

import com.craveflow.dto.AdminDashboardResponseDto;
import com.craveflow.dto.OrderSummaryResponseDto;
import com.craveflow.entity.Order;
import com.craveflow.enums.OrderStatus;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Platform administration and analytics")
public class AdminController {

    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderMapper orderMapper;

    public AdminController(RestaurantRepository restaurantRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository,
                           DeliveryPartnerRepository deliveryPartnerRepository,
                           OrderMapper orderMapper) {
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.deliveryPartnerRepository = deliveryPartnerRepository;
        this.orderMapper = orderMapper;
    }

    @Operation(summary = "Get platform metrics and recent orders")
    @GetMapping("/dashboard")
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
}
