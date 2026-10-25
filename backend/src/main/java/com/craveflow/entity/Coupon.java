package com.craveflow.entity;

import com.craveflow.enums.DiscountType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "coupons", indexes = {
        @Index(name = "idx_coupon_code", columnList = "code", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon extends BaseEntity {

    @NotBlank
    @Size(max = 30)
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Size(max = 255)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private DiscountType discountType;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;

    @Builder.Default
    @PositiveOrZero
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumOrderAmount = BigDecimal.ZERO;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal maximumDiscount;

    @NotNull
    @Column(nullable = false)
    private Instant validFrom;

    @NotNull
    @Column(nullable = false)
    private Instant validUntil;

    @Positive
    private Integer usageLimit;

    @Builder.Default
    @PositiveOrZero
    @Column(nullable = false)
    private int usedCount = 0;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;
}
