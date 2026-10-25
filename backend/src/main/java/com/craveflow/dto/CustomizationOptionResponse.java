package com.craveflow.dto;

import java.math.BigDecimal;

public record CustomizationOptionResponse(
        String id,
        String name,
        BigDecimal price
) {
}
