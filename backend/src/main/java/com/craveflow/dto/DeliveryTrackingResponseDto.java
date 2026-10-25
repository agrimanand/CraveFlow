package com.craveflow.dto;

import com.craveflow.enums.DeliveryStatus;
import com.craveflow.enums.OrderStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record DeliveryTrackingResponseDto(
        UUID orderId,
        UUID trackingId,
        Double latitude,
        Double longitude,
        DeliveryStatus deliveryStatus,
        OrderStatus orderStatus,
        Double restaurantLat,
        Double restaurantLng,
        Double deliveryLat,
        Double deliveryLng,
        Integer estimatedArrivalMinutes,
        Instant lastUpdatedAt,
        DeliveryPartnerSummaryDto deliveryPartner
) {
    @JsonProperty("id")
    public UUID id() {
        return trackingId;
    }
}
