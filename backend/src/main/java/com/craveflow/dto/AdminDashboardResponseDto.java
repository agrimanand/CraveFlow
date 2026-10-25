package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboardResponseDto(
        long totalRestaurants,
        long totalOrders,
        long totalUsers,
        long totalDeliveryPartners,
        BigDecimal totalRevenue,
        List<OrderSummaryResponseDto> recentOrders
) {
}
