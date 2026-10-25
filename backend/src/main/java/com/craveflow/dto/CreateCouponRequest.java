package com.craveflow.dto;

import com.craveflow.enums.DiscountType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateCouponRequest(
        @NotBlank(message = "Coupon code is required")
        @Size(min = 3, max = 30, message = "Coupon code must be between 3 and 30 characters")
        String code,

        @Size(max = 255, message = "Description must not exceed 255 characters")
        String description,

        @NotNull(message = "Discount type is required")
        DiscountType discountType,

        @NotNull(message = "Discount value is required")
        @Positive(message = "Discount value must be positive")
        BigDecimal discountValue,

        @PositiveOrZero(message = "Minimum order amount must be zero or positive")
        BigDecimal minimumOrderAmount,

        @NotNull(message = "Maximum discount is required")
        @Positive(message = "Maximum discount must be positive")
        BigDecimal maximumDiscount,

        @NotNull(message = "Valid from date is required")
        Instant validFrom,

        @NotNull(message = "Valid until date is required")
        Instant validUntil,

        @Positive(message = "Usage limit must be positive")
        Integer usageLimit
) {
}
