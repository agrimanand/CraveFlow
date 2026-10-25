package com.craveflow.controller;

import com.craveflow.dto.PaymentRequestDto;
import com.craveflow.dto.PaymentResponseDto;
import com.craveflow.dto.PaymentStatusUpdateRequest;
import com.craveflow.enums.PaymentMethod;
import com.craveflow.enums.PaymentStatus;
import com.craveflow.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PaymentService paymentService;

    private PaymentResponseDto samplePaymentResponse(UUID paymentId, UUID orderId) {
        return new PaymentResponseDto(
                paymentId,
                orderId,
                PaymentMethod.UPI,
                PaymentStatus.PENDING,
                "TXN-ABC12345",
                new BigDecimal("450.00"),
                null,
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void createPayment_authenticatedCustomer_returns201() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        PaymentRequestDto request = new PaymentRequestDto(orderId, PaymentMethod.UPI, new BigDecimal("450.00"), "TXN-ABC12345");

        when(paymentService.createPayment(eq("alice@test.com"), any(PaymentRequestDto.class)))
                .thenReturn(samplePaymentResponse(paymentId, orderId));

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(paymentId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(450.00));
    }

    @Test
    void createPayment_unauthenticated_returns403() throws Exception {
        PaymentRequestDto request = new PaymentRequestDto(UUID.randomUUID(), PaymentMethod.CARD, new BigDecimal("200.00"));

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void createPayment_missingFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").exists())
                .andExpect(jsonPath("$.errors.method").exists())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getPaymentById_returns200() throws Exception {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        when(paymentService.getPaymentById(eq("alice@test.com"), eq(paymentId)))
                .thenReturn(samplePaymentResponse(paymentId, orderId));

        mockMvc.perform(get("/payments/{id}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId.toString()))
                .andExpect(jsonPath("$.orderId").value(orderId.toString()));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getPaymentByOrderId_returns200() throws Exception {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        when(paymentService.getPaymentByOrderId(eq("alice@test.com"), eq(orderId)))
                .thenReturn(samplePaymentResponse(paymentId, orderId));

        mockMvc.perform(get("/payments/order/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId.toString()))
                .andExpect(jsonPath("$.orderId").value(orderId.toString()));
    }

    @Test
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void updatePaymentStatus_validRequest_returns200() throws Exception {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.SUCCESS);

        PaymentResponseDto updated = new PaymentResponseDto(
                paymentId, orderId, PaymentMethod.UPI, PaymentStatus.SUCCESS, "TXN-123",
                new BigDecimal("450.00"), Instant.now(), Instant.now(), Instant.now()
        );

        when(paymentService.updatePaymentStatus(eq("owner@test.com"), eq(paymentId), any(PaymentStatusUpdateRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(patch("/payments/{id}/status", paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void updatePaymentStatus_customerUnauthorized_returns403() throws Exception {
        UUID paymentId = UUID.randomUUID();
        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.SUCCESS);

        mockMvc.perform(patch("/payments/{id}/status", paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void refundPayment_returns200() throws Exception {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentResponseDto refunded = new PaymentResponseDto(
                paymentId, orderId, PaymentMethod.UPI, PaymentStatus.REFUNDED, "TXN-123",
                new BigDecimal("450.00"), Instant.now(), Instant.now(), Instant.now()
        );

        when(paymentService.refundPayment(eq("owner@test.com"), eq(paymentId)))
                .thenReturn(refunded);

        mockMvc.perform(post("/payments/{id}/refund", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
    }
}
