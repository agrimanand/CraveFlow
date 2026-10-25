package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.Coupon;
import com.craveflow.enums.DiscountType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.CouponMapper;
import com.craveflow.repository.CouponRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @Spy
    private CouponMapper couponMapper = new CouponMapper();

    @InjectMocks
    private CouponService couponService;

    private Coupon activeCoupon;
    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.now();

        activeCoupon = Coupon.builder()
                .code("SAVE20")
                .description("20% off on all orders")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(20))
                .minimumOrderAmount(BigDecimal.valueOf(200))
                .maximumDiscount(BigDecimal.valueOf(100))
                .validFrom(now.minus(1, ChronoUnit.DAYS))
                .validUntil(now.plus(30, ChronoUnit.DAYS))
                .usageLimit(100)
                .build();
        activeCoupon.setId(UUID.randomUUID());
        activeCoupon.setCreatedAt(now);
        activeCoupon.setUpdatedAt(now);
    }

    // ══════════════════════════════════════════════════════════════════════
    // Create Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Create Coupon")
    class CreateCouponTests {

        @Test
        @DisplayName("Success - creates coupon with valid data")
        void createCoupon_success() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "FLAT50", "Flat Rs.50 off", DiscountType.FIXED,
                    BigDecimal.valueOf(50), BigDecimal.valueOf(300),
                    BigDecimal.valueOf(50),
                    now.minus(1, ChronoUnit.HOURS), now.plus(7, ChronoUnit.DAYS),
                    500
            );

            when(couponRepository.existsByCode("FLAT50")).thenReturn(false);
            when(couponRepository.save(any(Coupon.class))).thenAnswer(invocation -> {
                Coupon c = invocation.getArgument(0);
                c.setId(UUID.randomUUID());
                c.setCreatedAt(now);
                c.setUpdatedAt(now);
                return c;
            });

            CouponResponseDto response = couponService.createCoupon(request);

            assertThat(response).isNotNull();
            assertThat(response.code()).isEqualTo("FLAT50");
            assertThat(response.discountType()).isEqualTo(DiscountType.FIXED);
            assertThat(response.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(50));
            assertThat(response.isActive()).isTrue();
            verify(couponRepository).save(any(Coupon.class));
        }

        @Test
        @DisplayName("Success - normalizes code to uppercase")
        void createCoupon_normalizesCode() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "  summer10  ", "Summer deal", DiscountType.PERCENTAGE,
                    BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.valueOf(50),
                    now, now.plus(1, ChronoUnit.DAYS), null
            );

            when(couponRepository.existsByCode("SUMMER10")).thenReturn(false);
            when(couponRepository.save(any(Coupon.class))).thenAnswer(invocation -> {
                Coupon c = invocation.getArgument(0);
                c.setId(UUID.randomUUID());
                c.setCreatedAt(now);
                c.setUpdatedAt(now);
                return c;
            });

            CouponResponseDto response = couponService.createCoupon(request);

            assertThat(response.code()).isEqualTo("SUMMER10");
        }

        @Test
        @DisplayName("Rejects duplicate coupon code")
        void createCoupon_duplicateCode_throwsException() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "SAVE20", "Duplicate", DiscountType.PERCENTAGE,
                    BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.valueOf(50),
                    now, now.plus(1, ChronoUnit.DAYS), null
            );

            when(couponRepository.existsByCode("SAVE20")).thenReturn(true);

            assertThatThrownBy(() -> couponService.createCoupon(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("Rejects validUntil before validFrom")
        void createCoupon_invalidDateRange_throwsException() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "BAD", "Bad dates", DiscountType.FIXED,
                    BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.valueOf(50),
                    now.plus(5, ChronoUnit.DAYS), now.minus(1, ChronoUnit.DAYS),
                    null
            );

            when(couponRepository.existsByCode("BAD")).thenReturn(false);

            assertThatThrownBy(() -> couponService.createCoupon(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Valid until date must be after");
        }

        @Test
        @DisplayName("Rejects percentage discount over 100%")
        void createCoupon_percentageOver100_throwsException() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "OVER100", "Too much", DiscountType.PERCENTAGE,
                    BigDecimal.valueOf(150), BigDecimal.ZERO, BigDecimal.valueOf(50),
                    now, now.plus(1, ChronoUnit.DAYS), null
            );

            when(couponRepository.existsByCode("OVER100")).thenReturn(false);

            assertThatThrownBy(() -> couponService.createCoupon(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Percentage discount cannot exceed 100%");
        }

        @Test
        @DisplayName("Success - defaults minimumOrderAmount to zero when null")
        void createCoupon_nullMinOrderAmount_defaultsToZero() {
            CreateCouponRequest request = new CreateCouponRequest(
                    "ZERO", "Zero minimum", DiscountType.FIXED,
                    BigDecimal.TEN, null, BigDecimal.valueOf(50),
                    now, now.plus(1, ChronoUnit.DAYS), null
            );

            when(couponRepository.existsByCode("ZERO")).thenReturn(false);
            when(couponRepository.save(any(Coupon.class))).thenAnswer(invocation -> {
                Coupon c = invocation.getArgument(0);
                c.setId(UUID.randomUUID());
                c.setCreatedAt(now);
                c.setUpdatedAt(now);
                return c;
            });

            CouponResponseDto response = couponService.createCoupon(request);

            assertThat(response.minimumOrderAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Get Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Get Coupon")
    class GetCouponTests {

        @Test
        @DisplayName("Get by ID - Success")
        void getCouponById_success() {
            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));

            CouponResponseDto response = couponService.getCouponById(activeCoupon.getId());

            assertThat(response.id()).isEqualTo(activeCoupon.getId());
            assertThat(response.code()).isEqualTo("SAVE20");
        }

        @Test
        @DisplayName("Get by ID - Not found")
        void getCouponById_notFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            when(couponRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> couponService.getCouponById(unknownId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Coupon");
        }

        @Test
        @DisplayName("Get by code - Success")
        void getCouponByCode_success() {
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponResponseDto response = couponService.getCouponByCode("save20");

            assertThat(response.code()).isEqualTo("SAVE20");
        }

        @Test
        @DisplayName("Get by code - Not found")
        void getCouponByCode_notFound_throwsException() {
            when(couponRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> couponService.getCouponByCode("unknown"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // List Coupons
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("List Coupons")
    class ListCouponTests {

        @Test
        @DisplayName("Get all coupons - paginated")
        void getAllCoupons_returnsPaged() {
            Page<Coupon> page = new PageImpl<>(List.of(activeCoupon));
            when(couponRepository.findAll(any(Pageable.class))).thenReturn(page);

            PagedResponse<CouponResponseDto> response = couponService.getAllCoupons(0, 10);

            assertThat(response.content()).hasSize(1);
            assertThat(response.content().get(0).code()).isEqualTo("SAVE20");
            assertThat(response.totalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("Get active coupons - filters expired ones")
        void getActiveCoupons_filtersExpired() {
            Coupon expiredCoupon = Coupon.builder()
                    .code("EXPIRED")
                    .discountType(DiscountType.FIXED)
                    .discountValue(BigDecimal.TEN)
                    .minimumOrderAmount(BigDecimal.ZERO)
                    .maximumDiscount(BigDecimal.TEN)
                    .validFrom(now.minus(30, ChronoUnit.DAYS))
                    .validUntil(now.minus(1, ChronoUnit.DAYS))
                    .build();
            expiredCoupon.setId(UUID.randomUUID());
            expiredCoupon.setCreatedAt(now);
            expiredCoupon.setUpdatedAt(now);

            when(couponRepository.findByIsActiveTrue()).thenReturn(List.of(activeCoupon, expiredCoupon));

            List<CouponResponseDto> result = couponService.getActiveCoupons();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).code()).isEqualTo("SAVE20");
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Update Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Update Coupon")
    class UpdateCouponTests {

        @Test
        @DisplayName("Success - updates description and discount value")
        void updateCoupon_success() {
            UpdateCouponRequest request = new UpdateCouponRequest(
                    "Updated description", null, BigDecimal.valueOf(25),
                    null, null, null, null, null, null
            );

            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(i -> i.getArgument(0));

            CouponResponseDto result = couponService.updateCoupon(activeCoupon.getId(), request);

            assertThat(result.description()).isEqualTo("Updated description");
            assertThat(result.discountValue()).isEqualByComparingTo(BigDecimal.valueOf(25));
        }

        @Test
        @DisplayName("Not found")
        void updateCoupon_notFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            UpdateCouponRequest request = new UpdateCouponRequest(
                    "desc", null, null, null, null, null, null, null, null
            );

            when(couponRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> couponService.updateCoupon(unknownId, request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("Rejects percentage over 100% after update")
        void updateCoupon_percentageOver100_throwsException() {
            UpdateCouponRequest request = new UpdateCouponRequest(
                    null, null, BigDecimal.valueOf(150),
                    null, null, null, null, null, null
            );

            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));

            assertThatThrownBy(() -> couponService.updateCoupon(activeCoupon.getId(), request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Percentage discount cannot exceed 100%");
        }

        @Test
        @DisplayName("Rejects invalid date range after update")
        void updateCoupon_invalidDateRange_throwsException() {
            UpdateCouponRequest request = new UpdateCouponRequest(
                    null, null, null, null, null,
                    now.plus(10, ChronoUnit.DAYS),
                    now.minus(1, ChronoUnit.DAYS),
                    null, null
            );

            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));

            assertThatThrownBy(() -> couponService.updateCoupon(activeCoupon.getId(), request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Valid until date must be after");
        }

        @Test
        @DisplayName("Success - deactivates coupon via isActive field")
        void updateCoupon_deactivate() {
            UpdateCouponRequest request = new UpdateCouponRequest(
                    null, null, null, null, null, null, null, null, false
            );

            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(i -> i.getArgument(0));

            CouponResponseDto result = couponService.updateCoupon(activeCoupon.getId(), request);

            assertThat(result.isActive()).isFalse();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Deactivate Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Deactivate Coupon")
    class DeactivateCouponTests {

        @Test
        @DisplayName("Success")
        void deactivateCoupon_success() {
            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));

            couponService.deactivateCoupon(activeCoupon.getId());

            verify(couponRepository).save(argThat(c -> !c.isActive()));
        }

        @Test
        @DisplayName("Already deactivated - throws exception")
        void deactivateCoupon_alreadyInactive_throwsException() {
            activeCoupon.setActive(false);
            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));

            assertThatThrownBy(() -> couponService.deactivateCoupon(activeCoupon.getId()))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already deactivated");
        }

        @Test
        @DisplayName("Not found")
        void deactivateCoupon_notFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            when(couponRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> couponService.deactivateCoupon(unknownId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Validate Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Validate Coupon")
    class ValidateCouponTests {

        @Test
        @DisplayName("Valid percentage coupon")
        void validateCoupon_validPercentage() {
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("save20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isTrue();
            assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(100)); // 20% of 500 = 100, capped at maximumDiscount 100
            assertThat(result.message()).contains("save");
        }

        @Test
        @DisplayName("Valid percentage coupon - discount capped at maximumDiscount")
        void validateCoupon_cappedAtMaxDiscount() {
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(1000));

            // 20% of 1000 = 200, but max discount is 100
            assertThat(result.valid()).isTrue();
            assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(100));
        }

        @Test
        @DisplayName("Valid fixed coupon")
        void validateCoupon_validFixed() {
            Coupon fixedCoupon = Coupon.builder()
                    .code("FLAT50")
                    .discountType(DiscountType.FIXED)
                    .discountValue(BigDecimal.valueOf(50))
                    .minimumOrderAmount(BigDecimal.valueOf(200))
                    .maximumDiscount(BigDecimal.valueOf(50))
                    .validFrom(now.minus(1, ChronoUnit.DAYS))
                    .validUntil(now.plus(7, ChronoUnit.DAYS))
                    .build();
            fixedCoupon.setId(UUID.randomUUID());

            when(couponRepository.findByCode("FLAT50")).thenReturn(Optional.of(fixedCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("FLAT50", BigDecimal.valueOf(300));

            assertThat(result.valid()).isTrue();
            assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50));
        }

        @Test
        @DisplayName("Invalid - coupon not found")
        void validateCoupon_notFound() {
            when(couponRepository.findByCode("NONEXIST")).thenReturn(Optional.empty());

            CouponValidationResponseDto result = couponService.validateCoupon("NONEXIST", BigDecimal.valueOf(100));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("not found");
        }

        @Test
        @DisplayName("Invalid - coupon inactive")
        void validateCoupon_inactive() {
            activeCoupon.setActive(false);
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("no longer active");
        }

        @Test
        @DisplayName("Invalid - coupon not yet valid")
        void validateCoupon_notYetValid() {
            activeCoupon.setValidFrom(now.plus(5, ChronoUnit.DAYS));
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("not yet valid");
        }

        @Test
        @DisplayName("Invalid - coupon expired")
        void validateCoupon_expired() {
            activeCoupon.setValidUntil(now.minus(1, ChronoUnit.HOURS));
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("expired");
        }

        @Test
        @DisplayName("Invalid - usage limit reached")
        void validateCoupon_usageLimitReached() {
            activeCoupon.setUsedCount(100);
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("usage limit");
        }

        @Test
        @DisplayName("Invalid - order below minimum amount")
        void validateCoupon_belowMinimum() {
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(100));

            assertThat(result.valid()).isFalse();
            assertThat(result.message()).contains("must be at least");
        }

        @Test
        @DisplayName("Valid - no usage limit set")
        void validateCoupon_noUsageLimit() {
            activeCoupon.setUsageLimit(null);
            activeCoupon.setUsedCount(9999);
            when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(activeCoupon));

            CouponValidationResponseDto result = couponService.validateCoupon("SAVE20", BigDecimal.valueOf(500));

            assertThat(result.valid()).isTrue();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Calculate Discount
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Calculate Discount")
    class CalculateDiscountTests {

        @Test
        @DisplayName("Percentage discount under cap")
        void calculateDiscount_percentageUnderCap() {
            BigDecimal result = couponService.calculateDiscount(activeCoupon, BigDecimal.valueOf(300));
            // 20% of 300 = 60, max = 100 → 60
            assertThat(result).isEqualByComparingTo(BigDecimal.valueOf(60));
        }

        @Test
        @DisplayName("Percentage discount hits cap")
        void calculateDiscount_percentageHitsCap() {
            BigDecimal result = couponService.calculateDiscount(activeCoupon, BigDecimal.valueOf(600));
            // 20% of 600 = 120, max = 100 → 100
            assertThat(result).isEqualByComparingTo(BigDecimal.valueOf(100));
        }

        @Test
        @DisplayName("Fixed discount capped at order amount")
        void calculateDiscount_fixedCappedAtOrderAmount() {
            Coupon bigFixed = Coupon.builder()
                    .code("BIG")
                    .discountType(DiscountType.FIXED)
                    .discountValue(BigDecimal.valueOf(500))
                    .maximumDiscount(BigDecimal.valueOf(500))
                    .build();

            BigDecimal result = couponService.calculateDiscount(bigFixed, BigDecimal.valueOf(200));
            // Fixed 500, but order is only 200 → 200
            assertThat(result).isEqualByComparingTo(BigDecimal.valueOf(200));
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Increment Usage Count
    // ══════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Increment Usage Count")
    class IncrementUsageTests {

        @Test
        @DisplayName("Success - increments count")
        void incrementUsageCount_success() {
            int originalCount = activeCoupon.getUsedCount();
            when(couponRepository.findById(activeCoupon.getId())).thenReturn(Optional.of(activeCoupon));
            when(couponRepository.save(any(Coupon.class))).thenAnswer(i -> i.getArgument(0));

            couponService.incrementUsageCount(activeCoupon.getId());

            verify(couponRepository).save(argThat(c -> c.getUsedCount() == originalCount + 1));
        }

        @Test
        @DisplayName("Not found")
        void incrementUsageCount_notFound_throwsException() {
            UUID unknownId = UUID.randomUUID();
            when(couponRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> couponService.incrementUsageCount(unknownId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
