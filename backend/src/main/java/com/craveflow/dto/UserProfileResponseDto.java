package com.craveflow.dto;

import java.util.UUID;

public record UserProfileResponseDto(
        UUID id,
        String name,
        String email,
        String phone,
        String role,
        String profileImage
) {
}
