package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RestaurantDashboardStatsDto(
        long totalOrders,
        long todayOrders,
        long placedOrders,
        long confirmedOrders,
        long preparingOrders,
        long readyForPickupOrders,
        long outForDeliveryOrders,
        long deliveredOrders,
        long cancelledOrders,
        BigDecimal totalRevenue,
        UUID restaurantId,
        String restaurantName
) {
}
