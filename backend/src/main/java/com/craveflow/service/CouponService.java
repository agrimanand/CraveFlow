package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.Coupon;
import com.craveflow.enums.DiscountType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.CouponMapper;
import com.craveflow.repository.CouponRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponMapper couponMapper;

    public CouponService(CouponRepository couponRepository, CouponMapper couponMapper) {
        this.couponRepository = couponRepository;
        this.couponMapper = couponMapper;
    }

    @Transactional
    public CouponResponseDto createCoupon(CreateCouponRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();

        if (couponRepository.existsByCode(normalizedCode)) {
            throw new BadRequestException("Coupon code '" + normalizedCode + "' already exists.");
        }

        if (request.validUntil().isBefore(request.validFrom())) {
            throw new BadRequestException("Valid until date must be after valid from date.");
        }

        if (request.discountType() == DiscountType.PERCENTAGE
                && request.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage discount cannot exceed 100%.");
        }

        Coupon coupon = Coupon.builder()
                .code(normalizedCode)
                .description(request.description())
                .discountType(request.discountType())
                .discountValue(request.discountValue())
                .minimumOrderAmount(request.minimumOrderAmount() != null
                        ? request.minimumOrderAmount()
                        : BigDecimal.ZERO)
                .maximumDiscount(request.maximumDiscount())
                .validFrom(request.validFrom())
                .validUntil(request.validUntil())
                .usageLimit(request.usageLimit())
                .build();

        Coupon saved = couponRepository.save(coupon);
        return couponMapper.toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public CouponResponseDto getCouponById(UUID couponId) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", "id", couponId));
        return couponMapper.toResponseDto(coupon);
    }

    @Transactional(readOnly = true)
    public CouponResponseDto getCouponByCode(String code) {
        String normalizedCode = code.trim().toUpperCase();
        Coupon coupon = couponRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", "code", normalizedCode));
        return couponMapper.toResponseDto(coupon);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CouponResponseDto> getAllCoupons(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Coupon> couponPage = couponRepository.findAll(pageable);

        List<CouponResponseDto> content = couponPage.getContent().stream()
                .map(couponMapper::toResponseDto)
                .toList();

        return new PagedResponse<>(
                content,
                couponPage.getNumber(),
                couponPage.getSize(),
                couponPage.getTotalElements(),
                couponPage.getTotalPages(),
                couponPage.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public List<CouponResponseDto> getActiveCoupons() {
        return couponRepository.findByIsActiveTrue().stream()
                .filter(coupon -> coupon.getValidUntil().isAfter(Instant.now()))
                .map(couponMapper::toResponseDto)
                .toList();
    }

    @Transactional
    public CouponResponseDto updateCoupon(UUID couponId, UpdateCouponRequest request) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", "id", couponId));

        if (request.description() != null) {
            coupon.setDescription(request.description());
        }

        if (request.discountType() != null) {
            coupon.setDiscountType(request.discountType());
        }

        if (request.discountValue() != null) {
            coupon.setDiscountValue(request.discountValue());
        }

        // Validate percentage discount after applying possible updates
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE
                && coupon.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage discount cannot exceed 100%.");
        }

        if (request.minimumOrderAmount() != null) {
            coupon.setMinimumOrderAmount(request.minimumOrderAmount());
        }

        if (request.maximumDiscount() != null) {
            coupon.setMaximumDiscount(request.maximumDiscount());
        }

        if (request.validFrom() != null) {
            coupon.setValidFrom(request.validFrom());
        }

        if (request.validUntil() != null) {
            coupon.setValidUntil(request.validUntil());
        }

        // Validate date range after applying possible updates
        if (coupon.getValidUntil().isBefore(coupon.getValidFrom())) {
            throw new BadRequestException("Valid until date must be after valid from date.");
        }

        if (request.usageLimit() != null) {
            coupon.setUsageLimit(request.usageLimit());
        }

        if (request.isActive() != null) {
            coupon.setActive(request.isActive());
        }

        Coupon updated = couponRepository.save(coupon);
        return couponMapper.toResponseDto(updated);
    }

    @Transactional
    public void deactivateCoupon(UUID couponId) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", "id", couponId));

        if (!coupon.isActive()) {
            throw new BadRequestException("Coupon is already deactivated.");
        }

        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    @Transactional(readOnly = true)
    public CouponValidationResponseDto validateCoupon(String code, BigDecimal orderAmount) {
        String normalizedCode = code.trim().toUpperCase();

        Coupon coupon = couponRepository.findByCode(normalizedCode).orElse(null);
        if (coupon == null) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Coupon code not found.");
        }

        if (!coupon.isActive()) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Coupon is no longer active.");
        }

        Instant now = Instant.now();
        if (now.isBefore(coupon.getValidFrom())) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Coupon is not yet valid.");
        }

        if (now.isAfter(coupon.getValidUntil())) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Coupon has expired.");
        }

        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Coupon usage limit has been reached.");
        }

        if (orderAmount.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            return new CouponValidationResponseDto(false, normalizedCode, BigDecimal.ZERO,
                    "Order amount must be at least " + coupon.getMinimumOrderAmount() + " to use this coupon.");
        }

        BigDecimal discount = calculateDiscount(coupon, orderAmount);

        return new CouponValidationResponseDto(true, normalizedCode, discount,
                "Coupon applied successfully! You save " + discount + ".");
    }

    /**
     * Calculates the effective discount for a given coupon and order amount.
     * Exposed for reuse by OrderService when applying a coupon during order placement.
     */
    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderAmount) {
        BigDecimal discount;

        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderAmount
                    .multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }

        // Cap at maximum discount
        if (discount.compareTo(coupon.getMaximumDiscount()) > 0) {
            discount = coupon.getMaximumDiscount();
        }

        // Discount cannot exceed order amount
        if (discount.compareTo(orderAmount) > 0) {
            discount = orderAmount;
        }

        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public void incrementUsageCount(UUID couponId) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", "id", couponId));
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);
    }
}
