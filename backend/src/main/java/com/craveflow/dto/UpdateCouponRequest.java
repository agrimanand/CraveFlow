package com.craveflow.dto;

import com.craveflow.enums.DiscountType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record UpdateCouponRequest(
        @Size(max = 255, message = "Description must not exceed 255 characters")
        String description,

        DiscountType discountType,

        @Positive(message = "Discount value must be positive")
        BigDecimal discountValue,

        @PositiveOrZero(message = "Minimum order amount must be zero or positive")
        BigDecimal minimumOrderAmount,

        @Positive(message = "Maximum discount must be positive")
        BigDecimal maximumDiscount,

        Instant validFrom,

        Instant validUntil,

        @Positive(message = "Usage limit must be positive")
        Integer usageLimit,

        Boolean isActive
) {
}
