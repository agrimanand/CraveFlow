package com.craveflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record CartItemSyncDto(
        @NotNull(message = "Food item ID is required")
        UUID foodItemId,

        @Positive(message = "Quantity must be positive")
        int quantity
) {}
