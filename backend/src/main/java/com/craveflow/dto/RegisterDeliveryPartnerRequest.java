package com.craveflow.dto;

import com.craveflow.enums.VehicleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterDeliveryPartnerRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password,

        @NotBlank(message = "Phone number is required")
        @Size(max = 15, message = "Phone must not exceed 15 characters")
        String phone,

        @NotNull(message = "Vehicle type is required")
        VehicleType vehicleType,

        @Size(max = 20, message = "Vehicle number must not exceed 20 characters")
        String vehicleNumber
) {
}
