package com.craveflow.dto;

import java.math.BigDecimal;

/**
 * Itemized bill calculation and pricing breakdown.
 */
public record BillSummaryDto(
        BigDecimal subtotal,
        BigDecimal deliveryFee,
        BigDecimal platformFee,
        BigDecimal gstFood,
        BigDecimal gstServices,
        BigDecimal totalTax,
        BigDecimal discount,
        String couponCode,
        BigDecimal totalAmount,
        double distanceKm,
        int estimatedDeliveryMin,
        int estimatedDeliveryMax,
        String pricingNotice
) {
}
