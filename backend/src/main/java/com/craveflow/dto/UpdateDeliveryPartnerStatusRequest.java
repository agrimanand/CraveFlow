package com.craveflow.dto;

public record UpdateDeliveryPartnerStatusRequest(
        Boolean isOnline,
        Boolean isAvailable,
        Double currentLatitude,
        Double currentLongitude
) {
}
