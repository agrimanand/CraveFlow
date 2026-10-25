package com.craveflow.dto;

import com.craveflow.enums.VehicleType;
import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryPartnerResponseDto(
        UUID id,
        UUID userId,
        String name,
        String email,
        String phone,
        VehicleType vehicleType,
        String vehicleNumber,
        boolean isOnline,
        boolean isAvailable,
        Double currentLatitude,
        Double currentLongitude,
        BigDecimal rating,
        int totalDeliveries
) {
}
