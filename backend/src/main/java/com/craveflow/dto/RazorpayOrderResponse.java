package com.craveflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RazorpayOrderResponse(
        String razorpayOrderId,
        String keyId,
        BigDecimal amount,
        String currency,
        UUID orderId
) {
}
