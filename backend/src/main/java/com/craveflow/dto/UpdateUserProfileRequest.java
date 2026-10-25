package com.craveflow.dto;

import jakarta.validation.constraints.Size;

public record UpdateUserProfileRequest(
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @Size(max = 15, message = "Phone must not exceed 15 characters")
        String phone,

        String profileImage
) {
}
