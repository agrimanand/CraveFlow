package com.craveflow.controller;

import com.craveflow.dto.AuthRequest;
import com.craveflow.dto.AuthResponse;
import com.craveflow.dto.RegisterRequest;
import com.craveflow.service.AuthService;
import com.craveflow.service.DeliveryPartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "User registration and login")
public class AuthController {

    private final AuthService authService;
    private final DeliveryPartnerService deliveryPartnerService;

    public AuthController(AuthService authService, DeliveryPartnerService deliveryPartnerService) {
        this.authService = authService;
        this.deliveryPartnerService = deliveryPartnerService;
    }

    @Operation(summary = "Register a new customer account")
    @ApiResponse(responseCode = "201", description = "Account created successfully")
    @ApiResponse(responseCode = "400", description = "Validation error or email already in use")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Log in with email and password")
    @ApiResponse(responseCode = "200", description = "Login successful")
    @ApiResponse(responseCode = "400", description = "Invalid credentials")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Register a new delivery partner account")
    @ApiResponse(responseCode = "201", description = "Delivery partner account created successfully")
    @ApiResponse(responseCode = "400", description = "Validation error or email/phone already in use")
    @PostMapping("/register/delivery-partner")
    public ResponseEntity<com.craveflow.dto.DeliveryPartnerResponseDto> registerDeliveryPartner(
            @Valid @RequestBody com.craveflow.dto.RegisterDeliveryPartnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryPartnerService.registerDeliveryPartner(request));
    }
}
