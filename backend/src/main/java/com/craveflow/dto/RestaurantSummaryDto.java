package com.craveflow.dto;

import java.util.UUID;

public record RestaurantSummaryDto(
        UUID id,
        String name,
        String address,
        boolean isOpen,
        boolean isActive,
        String ownerEmail
) {
}
