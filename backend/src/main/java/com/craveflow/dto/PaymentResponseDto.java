package com.craveflow.dto;

import com.craveflow.enums.PaymentMethod;
import com.craveflow.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponseDto(
        UUID id,
        UUID orderId,
        PaymentMethod method,
        PaymentStatus status,
        String transactionReference,
        BigDecimal amount,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt
) {
}
