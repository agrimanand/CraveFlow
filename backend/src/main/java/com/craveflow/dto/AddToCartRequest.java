package com.craveflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record AddToCartRequest(
        @NotNull UUID foodItemId,
        @Positive int quantity
) {
}
