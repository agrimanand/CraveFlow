package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.enums.OrderStatus;
import com.craveflow.service.OrderService;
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
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    private OrderResponseDto sampleOrderResponse() {
        UUID id = UUID.randomUUID();
        return new OrderResponseDto(
                id,
                UUID.randomUUID(),
                "Alice",
                "alice@test.com",
                "+919876543210",
                UUID.randomUUID(),
                "Burger House",
                UUID.randomUUID(),
                "123 Street, City",
                OrderStatus.PLACED,
                new BigDecimal("500.00"),
                new BigDecimal("40.00"),
                new BigDecimal("25.00"),
                BigDecimal.ZERO,
                new BigDecimal("565.00"),
                "Leave at door",
                Instant.now(),
                List.of(),
                Instant.now(),
                Instant.now()
        );
    }

    private OrderSummaryResponseDto sampleOrderSummary() {
        return new OrderSummaryResponseDto(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Alice",
                UUID.randomUUID(),
                "Burger House",
                OrderStatus.PLACED,
                2,
                new BigDecimal("565.00"),
                Instant.now()
        );
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void placeOrder_authenticatedCustomer_returns201() throws Exception {
        when(orderService.placeOrder(eq("alice@test.com"), any(PlaceOrderRequest.class)))
                .thenReturn(sampleOrderResponse());

        PlaceOrderRequest request = new PlaceOrderRequest(UUID.randomUUID(), "Leave at door");

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(565.00));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void calculateBill_asCustomer_returns200() throws Exception {
        BillSummaryDto bill = new BillSummaryDto(
                new BigDecimal("500.00"),
                BigDecimal.ZERO,
                new BigDecimal("5.00"),
                new BigDecimal("25.00"),
                new BigDecimal("0.90"),
                new BigDecimal("25.90"),
                BigDecimal.ZERO,
                null,
                new BigDecimal("530.90"),
                2.5,
                25,
                35,
                "Demo Pricing"
        );
        when(orderService.calculateBill(eq("alice@test.com"), any())).thenReturn(bill);

        mockMvc.perform(post("/orders/calculate-bill")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(500.00))
                .andExpect(jsonPath("$.totalAmount").value(530.90));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void placeOrder_missingAddress_returns400() throws Exception {
        String invalidJson = "{\"specialInstructions\": \"Doorbell ring\"}";

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deliveryAddressId").exists());
    }

    @Test
    void placeOrder_unauthenticated_returns403Or401() throws Exception {
        PlaceOrderRequest request = new PlaceOrderRequest(UUID.randomUUID(), "Doorbell");

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getCustomerOrders_returns200WithPagination() throws Exception {
        PagedResponse<OrderSummaryResponseDto> paged = new PagedResponse<>(
                List.of(sampleOrderSummary()), 0, 10, 1, 1, false
        );
        when(orderService.getCustomerOrders(eq("alice@test.com"), anyInt(), anyInt()))
                .thenReturn(paged);

        mockMvc.perform(get("/orders?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].restaurantName").value("Burger House"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getCustomerOrders_negativePage_returns400() throws Exception {
        mockMvc.perform(get("/orders?page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getOrderById_returns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.getOrderById(eq("alice@test.com"), eq(orderId)))
                .thenReturn(sampleOrderResponse());

        mockMvc.perform(get("/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantName").value("Burger House"))
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getOrderById_invalidUuid_returns400() throws Exception {
        mockMvc.perform(get("/orders/invalid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getRestaurantOrders_returns200() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        PagedResponse<OrderSummaryResponseDto> paged = new PagedResponse<>(
                List.of(sampleOrderSummary()), 0, 10, 1, 1, false
        );
        when(orderService.getRestaurantOrders(eq("owner@test.com"), eq(restaurantId), any(), anyInt(), anyInt()))
                .thenReturn(paged);

        mockMvc.perform(get("/orders/restaurant/{restaurantId}?status=PLACED", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void updateOrderStatus_validRequest_returns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.updateOrderStatus(eq("owner@test.com"), eq(orderId), any(OrderStatusUpdateRequest.class)))
                .thenReturn(sampleOrderResponse());

        OrderStatusUpdateRequest req = new OrderStatusUpdateRequest(OrderStatus.CONFIRMED);

        mockMvc.perform(patch("/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void updateOrderStatus_missingStatus_returns400() throws Exception {
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(patch("/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").exists());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void cancelOrder_authenticatedCustomer_returns200() throws Exception {
        UUID orderId = UUID.randomUUID();
        OrderResponseDto cancelled = new OrderResponseDto(
                orderId, UUID.randomUUID(), "Alice", "alice@test.com", "+919876543210",
                UUID.randomUUID(), "Burger House", UUID.randomUUID(), "123 Street",
                OrderStatus.CANCELLED, new BigDecimal("500.00"), new BigDecimal("40.00"),
                new BigDecimal("25.00"), BigDecimal.ZERO, new BigDecimal("565.00"),
                null, Instant.now(), List.of(), Instant.now(), Instant.now()
        );

        when(orderService.cancelOrder(eq("alice@test.com"), eq(orderId)))
                .thenReturn(cancelled);

        mockMvc.perform(patch("/orders/{id}/cancel", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
