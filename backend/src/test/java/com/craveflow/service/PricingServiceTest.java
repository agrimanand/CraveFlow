package com.craveflow.service;

import com.craveflow.dto.BillSummaryDto;
import com.craveflow.entity.Coupon;
import com.craveflow.entity.Restaurant;
import com.craveflow.enums.DiscountType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.repository.CouponRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private CouponRepository couponRepository;

    private PricingService pricingService;
    private Restaurant sampleRestaurant;

    @BeforeEach
    void setUp() {
        pricingService = new PricingService(
                new BigDecimal("0.05"),  // 5% food GST
                new BigDecimal("0.18"),  // 18% service GST
                new BigDecimal("5.00"),  // ₹5 platform fee
                new BigDecimal("30.00"), // ₹30 base delivery
                new BigDecimal("499.00"),// free delivery threshold
                new BigDecimal("10.00"), // ₹10 per extra km
                15.0,                    // 15 km max distance
                couponRepository
        );

        sampleRestaurant = Restaurant.builder()
                .name("Test Resto")
                .deliveryFee(new BigDecimal("30.00"))
                .latitude(12.9716)
                .longitude(77.5946)
                .estimatedDeliveryMin(25)
                .estimatedDeliveryMax(35)
                .build();
    }

    @Test
    @DisplayName("Should correctly compute food GST, platform fee GST, and base delivery for order below threshold")
    void testStandardBillCalculation() {
        // Subtotal ₹300, within 2.5 km
        BillSummaryDto bill = pricingService.calculateBill(
                new BigDecimal("300.00"),
                sampleRestaurant,
                12.9750,
                77.5980,
                null
        );

        assertNotNull(bill);
        assertEquals(new BigDecimal("300.00"), bill.subtotal());
        assertEquals(new BigDecimal("30.00"), bill.deliveryFee());
        assertEquals(new BigDecimal("5.00"), bill.platformFee());
        // 5% of 300 = 15.00
        assertEquals(new BigDecimal("15.00"), bill.gstFood());
        // 18% of 5.00 = 0.90
        assertEquals(new BigDecimal("0.90"), bill.gstServices());
        assertEquals(new BigDecimal("15.90"), bill.totalTax());
        assertEquals(BigDecimal.ZERO.setScale(2), bill.discount());
        // Total = 300 + 30 + 5 + 15.90 = 350.90
        assertEquals(new BigDecimal("350.90"), bill.totalAmount());
    }

    @Test
    @DisplayName("Should grant free delivery when subtotal reaches or exceeds free delivery threshold")
    void testFreeDeliveryThreshold() {
        // Subtotal ₹500 (>= ₹499)
        BillSummaryDto bill = pricingService.calculateBill(
                new BigDecimal("500.00"),
                sampleRestaurant,
                12.9750,
                77.5980,
                null
        );

        assertEquals(BigDecimal.ZERO.setScale(2), bill.deliveryFee());
        assertEquals(new BigDecimal("5.00"), bill.platformFee());
        // 5% of 500 = 25.00
        assertEquals(new BigDecimal("25.00"), bill.gstFood());
        assertEquals(new BigDecimal("0.90"), bill.gstServices());
        assertEquals(new BigDecimal("25.90"), bill.totalTax());
        // Total = 500 + 0 + 5 + 25.90 = 530.90
        assertEquals(new BigDecimal("530.90"), bill.totalAmount());
    }

    @Test
    @DisplayName("Should apply percentage coupon up to max discount limit")
    void testPercentageCouponWithCap() {
        Coupon coupon = Coupon.builder()
                .code("CRAVE20")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("20.00")) // 20%
                .maximumDiscount(new BigDecimal("100.00")) // capped at ₹100
                .minimumOrderAmount(new BigDecimal("300.00"))
                .usageLimit(100)
                .usedCount(10)
                .validFrom(Instant.now().minus(1, ChronoUnit.DAYS))
                .validUntil(Instant.now().plus(30, ChronoUnit.DAYS))
                .isActive(true)
                .build();

        when(couponRepository.findByCode("CRAVE20")).thenReturn(Optional.of(coupon));

        // Subtotal ₹600 -> 20% of 600 is 120, capped at 100
        BigDecimal discount = pricingService.validateAndCalculateDiscount("CRAVE20", new BigDecimal("600.00"));
        assertEquals(new BigDecimal("100.00"), discount);
    }

    @Test
    @DisplayName("Should reject coupon if order is below minimum required amount")
    void testCouponBelowMinimumOrderRejection() {
        Coupon coupon = Coupon.builder()
                .code("WELCOME150")
                .discountType(DiscountType.FIXED)
                .discountValue(new BigDecimal("150.00"))
                .maximumDiscount(new BigDecimal("150.00"))
                .minimumOrderAmount(new BigDecimal("499.00"))
                .isActive(true)
                .build();

        when(couponRepository.findByCode("WELCOME150")).thenReturn(Optional.of(coupon));

        assertThrows(BadRequestException.class, () ->
                pricingService.validateAndCalculateDiscount("WELCOME150", new BigDecimal("350.00"))
        );
    }
}
