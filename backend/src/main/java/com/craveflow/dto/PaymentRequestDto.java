package com.craveflow.dto;

import com.craveflow.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequestDto(
        @NotNull(message = "Order ID is required")
        UUID orderId,

        @NotNull(message = "Payment method is required")
        PaymentMethod method,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be positive")
        BigDecimal amount,

        String transactionReference
) {
    public PaymentRequestDto(UUID orderId, PaymentMethod method, BigDecimal amount) {
        this(orderId, method, amount, null);
    }
}
