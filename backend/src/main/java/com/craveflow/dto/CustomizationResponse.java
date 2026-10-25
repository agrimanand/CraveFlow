package com.craveflow.dto;

import java.util.List;

public record CustomizationResponse(
        String id,
        String name,
        String type,
        boolean required,
        List<CustomizationOptionResponse> options
) {
}
