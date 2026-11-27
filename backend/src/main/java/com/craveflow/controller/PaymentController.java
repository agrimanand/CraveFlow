package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/payments")
@Tag(name = "Payments", description = "Payment processing and management endpoints")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "Initiate/create payment for an order", description = "Creates a payment entry for the customer's order in PENDING status")
    @ApiResponse(responseCode = "201", description = "Payment initiated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request, mismatching amount, or duplicate payment")
    @ApiResponse(responseCode = "404", description = "Order not found")
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> createPayment(
            Authentication authentication,
            @Valid @RequestBody PaymentRequestDto request
    ) {
        PaymentResponseDto response = paymentService.createPayment(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Create Razorpay Order", description = "Initiates a Razorpay payment order for online checkout")
    @ApiResponse(responseCode = "200", description = "Razorpay order initiated")
    @ApiResponse(responseCode = "400", description = "Invalid request or Razorpay keys not configured")
    @PostMapping("/razorpay/create-order")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<RazorpayOrderResponse> createRazorpayOrder(
            Authentication authentication,
            @Valid @RequestBody RazorpayOrderRequest request
    ) {
        RazorpayOrderResponse response = paymentService.createRazorpayOrder(authentication.getName(), request.orderId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Verify Razorpay Payment", description = "Cryptographically verifies Razorpay payment signature and authorizes order")
    @ApiResponse(responseCode = "200", description = "Payment verified successfully")
    @ApiResponse(responseCode = "400", description = "Invalid signature or unauthorized")
    @PostMapping("/razorpay/verify")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> verifyRazorpayPayment(
            Authentication authentication,
            @Valid @RequestBody RazorpayVerifyRequest request
    ) {
        PaymentResponseDto response = paymentService.verifyRazorpayPayment(authentication.getName(), request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Process Cash On Delivery", description = "Selects Cash on Delivery as payment method for an order")
    @ApiResponse(responseCode = "200", description = "Cash on delivery confirmed")
    @PostMapping("/cod")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> processCashOnDelivery(
            Authentication authentication,
            @Valid @RequestBody RazorpayOrderRequest request
    ) {
        PaymentResponseDto response = paymentService.processCashOnDelivery(authentication.getName(), request.orderId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Mark Cash on Delivery collected", description = "Marks a COD payment as successfully collected upon delivery")
    @ApiResponse(responseCode = "200", description = "Payment marked as collected")
    @PostMapping("/order/{orderId}/collect-cod")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('RESTAURANT_ADMIN') or hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('DELIVERY_PARTNER')")
    public ResponseEntity<PaymentResponseDto> collectCodPayment(
            Authentication authentication,
            @PathVariable UUID orderId
    ) {
        PaymentResponseDto response = paymentService.collectCodPayment(authentication.getName(), orderId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Create and process sandbox payment", description = "Simulates instant payment authorization for sandbox testing")
    @PostMapping("/sandbox")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> createAndProcessSandboxPayment(
            Authentication authentication,
            @Valid @RequestBody PaymentRequestDto request
    ) {
        PaymentResponseDto response = paymentService.createAndProcessSandboxPayment(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Process pending sandbox payment", description = "Authorizes or fails a pending payment in sandbox mode")
    @PostMapping("/{id}/process-sandbox")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> processSandboxPayment(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean success
    ) {
        PaymentResponseDto response = paymentService.processSandboxPayment(authentication.getName(), id, success);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get payment details by ID", description = "Returns payment details if caller is authorized")
    @ApiResponse(responseCode = "200", description = "Payment details")
    @ApiResponse(responseCode = "400", description = "Unauthorized access or invalid UUID")
    @ApiResponse(responseCode = "404", description = "Payment not found")
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponseDto> getPaymentById(
            Authentication authentication,
            @Parameter(description = "Payment UUID") @PathVariable UUID id
    ) {
        PaymentResponseDto response = paymentService.getPaymentById(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get payment details by Order ID", description = "Returns payment details for the given order if caller is authorized")
    @ApiResponse(responseCode = "200", description = "Payment details")
    @ApiResponse(responseCode = "400", description = "Unauthorized access or invalid UUID")
    @ApiResponse(responseCode = "404", description = "Payment not found for the given order")
    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentResponseDto> getPaymentByOrderId(
            Authentication authentication,
            @Parameter(description = "Order UUID") @PathVariable UUID orderId
    ) {
        PaymentResponseDto response = paymentService.getPaymentByOrderId(authentication.getName(), orderId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update payment status", description = "Updates payment status following valid lifecycle transitions. Caller must be restaurant owner or admin.")
    @ApiResponse(responseCode = "200", description = "Payment status updated")
    @ApiResponse(responseCode = "400", description = "Invalid transition or unauthorized")
    @ApiResponse(responseCode = "404", description = "Payment not found")
    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> updatePaymentStatus(
            Authentication authentication,
            @Parameter(description = "Payment UUID") @PathVariable UUID id,
            @Valid @RequestBody PaymentStatusUpdateRequest request
    ) {
        PaymentResponseDto response = paymentService.updatePaymentStatus(authentication.getName(), id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Refund payment", description = "Refunds a successful payment. Caller must be restaurant owner or admin.")
    @ApiResponse(responseCode = "200", description = "Payment refunded")
    @ApiResponse(responseCode = "400", description = "Payment not successful or unauthorized")
    @ApiResponse(responseCode = "404", description = "Payment not found")
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('RESTAURANT_OWNER') or hasRole('ADMIN')")
    public ResponseEntity<PaymentResponseDto> refundPayment(
            Authentication authentication,
            @Parameter(description = "Payment UUID") @PathVariable UUID id
    ) {
        PaymentResponseDto response = paymentService.refundPayment(authentication.getName(), id);
        return ResponseEntity.ok(response);
    }
}
