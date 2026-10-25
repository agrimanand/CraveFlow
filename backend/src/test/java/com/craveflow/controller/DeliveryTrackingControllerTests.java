package com.craveflow.controller;

import com.craveflow.dto.DeliveryLocationUpdateRequest;
import com.craveflow.dto.DeliveryPartnerSummaryDto;
import com.craveflow.dto.DeliveryTrackingResponseDto;
import com.craveflow.enums.DeliveryStatus;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.VehicleType;
import com.craveflow.service.DeliveryTrackingService;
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
class DeliveryTrackingControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DeliveryTrackingService deliveryTrackingService;

    private DeliveryTrackingResponseDto sampleTrackingDto(UUID orderId) {
        return new DeliveryTrackingResponseDto(
                orderId,
                UUID.randomUUID(),
                12.9716,
                77.5946,
                DeliveryStatus.OUT_FOR_DELIVERY,
                OrderStatus.OUT_FOR_DELIVERY,
                12.9700,
                77.5900,
                12.9800,
                77.6000,
                20,
                Instant.now(),
                new DeliveryPartnerSummaryDto(
                        UUID.randomUUID(),
                        "Rider Dave",
                        "+919876543210",
                        VehicleType.BIKE,
                        "KA-01-1234",
                        new BigDecimal("4.8")
                )
        );
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getTracking_authenticatedCustomer_returns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(deliveryTrackingService.getTracking(eq("alice@test.com"), eq(orderId)))
                .thenReturn(sampleTrackingDto(orderId));

        mockMvc.perform(get("/orders/{orderId}/tracking", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.deliveryStatus").value("OUT_FOR_DELIVERY"))
                .andExpect(jsonPath("$.latitude").value(12.9716))
                .andExpect(jsonPath("$.longitude").value(77.5946))
                .andExpect(jsonPath("$.deliveryPartner.name").value("Rider Dave"));
    }

    @Test
    void getTracking_unauthenticated_returns403() throws Exception {
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(get("/orders/{orderId}/tracking", orderId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "rider@test.com", roles = {"DELIVERY_PARTNER"})
    void updateLocation_authenticatedPartner_returns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        DeliveryLocationUpdateRequest request = new DeliveryLocationUpdateRequest(12.9800, 77.6000);

        DeliveryTrackingResponseDto updatedDto = new DeliveryTrackingResponseDto(
                orderId,
                UUID.randomUUID(),
                12.9800,
                77.6000,
                DeliveryStatus.OUT_FOR_DELIVERY,
                OrderStatus.OUT_FOR_DELIVERY,
                12.9700,
                77.5900,
                12.9800,
                77.6000,
                15,
                Instant.now(),
                null
        );

        when(deliveryTrackingService.updateLocation(eq("rider@test.com"), eq(orderId), any(DeliveryLocationUpdateRequest.class)))
                .thenReturn(updatedDto);

        mockMvc.perform(patch("/delivery/tracking/{orderId}/location", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").value(12.9800))
                .andExpect(jsonPath("$.longitude").value(77.6000));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void updateLocation_customerRole_returns403() throws Exception {
        UUID orderId = UUID.randomUUID();
        DeliveryLocationUpdateRequest request = new DeliveryLocationUpdateRequest(12.9800, 77.6000);

        mockMvc.perform(patch("/delivery/tracking/{orderId}/location", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "rider@test.com", roles = {"DELIVERY_PARTNER"})
    void updateLocation_invalidCoordinates_returns400() throws Exception {
        UUID orderId = UUID.randomUUID();
        // Latitude 100 is out of [-90, 90] bounds
        String invalidJson = "{\"latitude\": 100.0, \"longitude\": 77.0}";

        mockMvc.perform(patch("/delivery/tracking/{orderId}/location", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.latitude").exists());
    }
}
