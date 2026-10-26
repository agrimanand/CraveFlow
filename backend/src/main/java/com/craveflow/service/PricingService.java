package com.craveflow.service;

import com.craveflow.dto.BillSummaryDto;
import com.craveflow.entity.Coupon;
import com.craveflow.entity.Restaurant;
import com.craveflow.enums.DiscountType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.repository.CouponRepository;
import com.craveflow.util.LocationUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Optional;

@Service
public class PricingService {

    private final BigDecimal foodGstRate;
    private final BigDecimal serviceGstRate;
    private final BigDecimal platformFee;
    private final BigDecimal baseDeliveryFee;
    private final BigDecimal freeDeliveryThreshold;
    private final BigDecimal extraKmRate;
    private final double maxDistanceKm;
    private final CouponRepository couponRepository;

    public PricingService(
            @Value("${app.pricing.food-gst-rate:0.05}") BigDecimal foodGstRate,
            @Value("${app.pricing.service-gst-rate:0.18}") BigDecimal serviceGstRate,
            @Value("${app.pricing.platform-fee:5.00}") BigDecimal platformFee,
            @Value("${app.pricing.base-delivery-fee:30.00}") BigDecimal baseDeliveryFee,
            @Value("${app.pricing.free-delivery-threshold:499.00}") BigDecimal freeDeliveryThreshold,
            @Value("${app.pricing.extra-km-rate:10.00}") BigDecimal extraKmRate,
            @Value("${app.pricing.max-distance-km:15.0}") double maxDistanceKm,
            CouponRepository couponRepository
    ) {
        this.foodGstRate = foodGstRate;
        this.serviceGstRate = serviceGstRate;
        this.platformFee = platformFee;
        this.baseDeliveryFee = baseDeliveryFee;
        this.freeDeliveryThreshold = freeDeliveryThreshold;
        this.extraKmRate = extraKmRate;
        this.maxDistanceKm = maxDistanceKm;
        this.couponRepository = couponRepository;
    }

    public BillSummaryDto calculateBill(
            BigDecimal subtotal,
            Restaurant restaurant,
            Double deliveryLat,
            Double deliveryLng,
            String couponCode
    ) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) < 0) {
            subtotal = BigDecimal.ZERO;
        }

        double distance = calculateDistanceKm(restaurant, deliveryLat, deliveryLng);
        if (distance > maxDistanceKm) {
            throw new BadRequestException("Delivery address is outside service range (distance: " +
                    String.format("%.1f", distance) + " km, maximum: " + maxDistanceKm + " km).");
        }

        // Delivery fee calculation:
        // Free delivery if subtotal exceeds free delivery threshold, otherwise base + distance extra
        BigDecimal deliveryFee;
        if (freeDeliveryThreshold.compareTo(BigDecimal.ZERO) > 0 && subtotal.compareTo(freeDeliveryThreshold) >= 0) {
            deliveryFee = BigDecimal.ZERO;
        } else {
            BigDecimal baseFee = restaurant != null && restaurant.getDeliveryFee() != null &&
                    restaurant.getDeliveryFee().compareTo(BigDecimal.ZERO) > 0
                    ? restaurant.getDeliveryFee()
                    : baseDeliveryFee;

            if (distance > 3.0) {
                double extraKm = distance - 3.0;
                BigDecimal extra = extraKmRate.multiply(BigDecimal.valueOf(Math.ceil(extraKm)));
                deliveryFee = baseFee.add(extra);
            } else {
                deliveryFee = baseFee;
            }
        }
        deliveryFee = deliveryFee.setScale(2, RoundingMode.HALF_UP);

        // Platform fee
        BigDecimal activePlatformFee = platformFee.setScale(2, RoundingMode.HALF_UP);

        // Itemized Tax calculation:
        // 5% GST on food subtotal
        BigDecimal gstFood = subtotal.multiply(foodGstRate).setScale(2, RoundingMode.HALF_UP);
        // 18% GST on platform fee
        BigDecimal gstServices = activePlatformFee.multiply(serviceGstRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalTax = gstFood.add(gstServices).setScale(2, RoundingMode.HALF_UP);

        // Coupon discount
        BigDecimal discount = BigDecimal.ZERO;
        String appliedCouponCode = null;
        if (couponCode != null && !couponCode.isBlank()) {
            appliedCouponCode = couponCode.trim().toUpperCase();
            discount = validateAndCalculateDiscount(appliedCouponCode, subtotal);
        }

        // Total amount
        BigDecimal totalAmount = subtotal
                .add(deliveryFee)
                .add(activePlatformFee)
                .add(totalTax)
                .subtract(discount)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        int minTime = (restaurant != null && restaurant.getEstimatedDeliveryMin() != null)
                ? restaurant.getEstimatedDeliveryMin() : 25;
        int maxTime = (restaurant != null && restaurant.getEstimatedDeliveryMax() != null)
                ? restaurant.getEstimatedDeliveryMax() : 35;
        if (distance > 5.0) {
            int extraMinutes = (int) Math.round((distance - 5.0) * 3);
            minTime += extraMinutes;
            maxTime += extraMinutes;
        }

        String notice = "Demo Pricing: GST computed at 5% on food items and 18% on platform fees. Displayed for educational and evaluation purposes.";

        return new BillSummaryDto(
                subtotal.setScale(2, RoundingMode.HALF_UP),
                deliveryFee,
                activePlatformFee,
                gstFood,
                gstServices,
                totalTax,
                discount.setScale(2, RoundingMode.HALF_UP),
                appliedCouponCode,
                totalAmount,
                Math.round(distance * 10.0) / 10.0,
                minTime,
                maxTime,
                notice
        );
    }

    public BigDecimal validateAndCalculateDiscount(String couponCode, BigDecimal subtotal) {
        Optional<Coupon> couponOpt = couponRepository.findByCode(couponCode);
        if (couponOpt.isEmpty()) {
            throw new BadRequestException("Invalid promo code: " + couponCode);
        }

        Coupon coupon = couponOpt.get();
        if (!coupon.isActive()) {
            throw new BadRequestException("Coupon '" + couponCode + "' is inactive.");
        }

        Instant now = Instant.now();
        if (coupon.getValidFrom() != null && now.isBefore(coupon.getValidFrom())) {
            throw new BadRequestException("Coupon '" + couponCode + "' is not yet valid.");
        }
        if (coupon.getValidUntil() != null && now.isAfter(coupon.getValidUntil())) {
            throw new BadRequestException("Coupon '" + couponCode + "' has expired.");
        }

        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BadRequestException("Coupon '" + couponCode + "' usage limit has been reached.");
        }

        if (coupon.getMinimumOrderAmount() != null && subtotal.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            throw new BadRequestException("Minimum order of ₹" +
                    coupon.getMinimumOrderAmount().setScale(0, RoundingMode.HALF_UP) +
                    " required for coupon '" + couponCode + "'.");
        }

        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            BigDecimal percentage = coupon.getDiscountValue().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            discount = subtotal.multiply(percentage);
        } else {
            discount = coupon.getDiscountValue();
        }

        if (coupon.getMaximumDiscount() != null && discount.compareTo(coupon.getMaximumDiscount()) > 0) {
            discount = coupon.getMaximumDiscount();
        }

        return discount.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }

    private double calculateDistanceKm(Restaurant restaurant, Double deliveryLat, Double deliveryLng) {
        if (deliveryLat == null || deliveryLng == null) {
            return 2.5; // reasonable demo default distance
        }
        double restLat = (restaurant != null && restaurant.getLatitude() != null) ? restaurant.getLatitude() : 12.9716;
        double restLng = (restaurant != null && restaurant.getLongitude() != null) ? restaurant.getLongitude() : 77.5946;
        return LocationUtils.calculateDistanceKm(deliveryLat, deliveryLng, restLat, restLng);
    }
}
