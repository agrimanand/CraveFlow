package com.craveflow.dto;

import java.util.UUID;

public record CalculateBillRequest(
        UUID deliveryAddressId,
        String couponCode
) {
}
