package com.craveflow.dto;

import com.craveflow.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;

public record PaymentStatusUpdateRequest(
        @NotNull(message = "Payment status is required")
        PaymentStatus status
) {
}
