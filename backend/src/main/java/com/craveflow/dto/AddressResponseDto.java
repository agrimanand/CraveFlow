package com.craveflow.dto;

import java.util.UUID;

public record AddressResponseDto(
        UUID id,
        String label,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        Double latitude,
        Double longitude,
        boolean isDefault
) {
}
