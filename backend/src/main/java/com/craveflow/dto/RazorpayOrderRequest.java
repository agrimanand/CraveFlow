package com.craveflow.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RazorpayOrderRequest(
        @NotNull(message = "Order ID is required")
        UUID orderId
) {
}
