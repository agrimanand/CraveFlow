package com.craveflow.dto;

import jakarta.validation.constraints.Size;

public record UpdateAddressRequest(
        @Size(max = 50, message = "Label must not exceed 50 characters")
        String label,

        String addressLine1,

        String addressLine2,

        @Size(max = 100, message = "City must not exceed 100 characters")
        String city,

        @Size(max = 100, message = "State must not exceed 100 characters")
        String state,

        @Size(max = 10, message = "Postal code must not exceed 10 characters")
        String postalCode,

        Double latitude,
        Double longitude,
        
        Boolean isDefault
) {
}
