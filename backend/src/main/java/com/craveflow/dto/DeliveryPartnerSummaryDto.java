package com.craveflow.dto;

import com.craveflow.enums.VehicleType;

import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryPartnerSummaryDto(
        UUID id,
        String name,
        String phone,
        VehicleType vehicleType,
        String vehicleNumber,
        BigDecimal rating
) {
}
