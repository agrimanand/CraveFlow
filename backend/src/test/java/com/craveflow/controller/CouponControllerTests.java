package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.enums.DiscountType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.service.CouponService;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CouponControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CouponService couponService;

    private final Instant now = Instant.now();

    private CouponResponseDto sampleCoupon(UUID id) {
        return new CouponResponseDto(
                id, "SAVE20", "20% off",
                DiscountType.PERCENTAGE, BigDecimal.valueOf(20),
                BigDecimal.valueOf(200), BigDecimal.valueOf(100),
                now.minus(1, ChronoUnit.DAYS), now.plus(30, ChronoUnit.DAYS),
                100, 5, true, now, now
        );
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin: Create Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void createCoupon_admin_returns201() throws Exception {
        UUID couponId = UUID.randomUUID();
        CreateCouponRequest request = new CreateCouponRequest(
                "SAVE20", "20% off", DiscountType.PERCENTAGE,
                BigDecimal.valueOf(20), BigDecimal.valueOf(200), BigDecimal.valueOf(100),
                now, now.plus(30, ChronoUnit.DAYS), 100
        );

        when(couponService.createCoupon(any(CreateCouponRequest.class)))
                .thenReturn(sampleCoupon(couponId));

        mockMvc.perform(post("/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(couponId.toString()))
                .andExpect(jsonPath("$.code").value("SAVE20"))
                .andExpect(jsonPath("$.discountType").value("PERCENTAGE"));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void createCoupon_customer_returns403() throws Exception {
        CreateCouponRequest request = new CreateCouponRequest(
                "SAVE20", "20% off", DiscountType.PERCENTAGE,
                BigDecimal.valueOf(20), BigDecimal.valueOf(200), BigDecimal.valueOf(100),
                now, now.plus(30, ChronoUnit.DAYS), 100
        );

        mockMvc.perform(post("/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createCoupon_unauthenticated_returns403() throws Exception {
        CreateCouponRequest request = new CreateCouponRequest(
                "SAVE20", "20% off", DiscountType.PERCENTAGE,
                BigDecimal.valueOf(20), BigDecimal.valueOf(200), BigDecimal.valueOf(100),
                now, now.plus(30, ChronoUnit.DAYS), 100
        );

        mockMvc.perform(post("/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void createCoupon_missingCode_returns400() throws Exception {
        String badRequest = """
                {
                    "discountType": "PERCENTAGE",
                    "discountValue": 20,
                    "maximumDiscount": 100,
                    "validFrom": "%s",
                    "validUntil": "%s"
                }
                """.formatted(now, now.plus(1, ChronoUnit.DAYS));

        mockMvc.perform(post("/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badRequest))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void createCoupon_duplicateCode_returns400() throws Exception {
        CreateCouponRequest request = new CreateCouponRequest(
                "SAVE20", "Duplicate", DiscountType.PERCENTAGE,
                BigDecimal.valueOf(20), BigDecimal.ZERO, BigDecimal.valueOf(100),
                now, now.plus(30, ChronoUnit.DAYS), null
        );

        when(couponService.createCoupon(any(CreateCouponRequest.class)))
                .thenThrow(new BadRequestException("Coupon code 'SAVE20' already exists."));

        mockMvc.perform(post("/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Coupon code 'SAVE20' already exists."));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin: Get All Coupons
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getAllCoupons_admin_returns200() throws Exception {
        PagedResponse<CouponResponseDto> paged = new PagedResponse<>(
                List.of(sampleCoupon(UUID.randomUUID())), 0, 10, 1, 1, false
        );

        when(couponService.getAllCoupons(anyInt(), anyInt())).thenReturn(paged);

        mockMvc.perform(get("/admin/coupons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void getAllCoupons_customer_returns403() throws Exception {
        mockMvc.perform(get("/admin/coupons"))
                .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin: Get Coupon by ID
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getCouponById_admin_returns200() throws Exception {
        UUID couponId = UUID.randomUUID();
        when(couponService.getCouponById(couponId)).thenReturn(sampleCoupon(couponId));

        mockMvc.perform(get("/admin/coupons/{id}", couponId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(couponId.toString()))
                .andExpect(jsonPath("$.code").value("SAVE20"));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getCouponById_notFound_returns404() throws Exception {
        UUID couponId = UUID.randomUUID();
        when(couponService.getCouponById(couponId))
                .thenThrow(new ResourceNotFoundException("Coupon", "id", couponId));

        mockMvc.perform(get("/admin/coupons/{id}", couponId))
                .andExpect(status().isNotFound());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin: Update Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void updateCoupon_admin_returns200() throws Exception {
        UUID couponId = UUID.randomUUID();
        UpdateCouponRequest request = new UpdateCouponRequest(
                "Updated", null, null, null, null, null, null, null, null
        );

        when(couponService.updateCoupon(eq(couponId), any(UpdateCouponRequest.class)))
                .thenReturn(sampleCoupon(couponId));

        mockMvc.perform(patch("/admin/coupons/{id}", couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(couponId.toString()));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void updateCoupon_customer_returns403() throws Exception {
        UUID couponId = UUID.randomUUID();
        UpdateCouponRequest request = new UpdateCouponRequest(
                "Hacked", null, null, null, null, null, null, null, null
        );

        mockMvc.perform(patch("/admin/coupons/{id}", couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin: Deactivate Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void deactivateCoupon_admin_returns204() throws Exception {
        UUID couponId = UUID.randomUUID();
        doNothing().when(couponService).deactivateCoupon(couponId);

        mockMvc.perform(delete("/admin/coupons/{id}", couponId))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void deactivateCoupon_alreadyInactive_returns400() throws Exception {
        UUID couponId = UUID.randomUUID();
        doThrow(new BadRequestException("Coupon is already deactivated."))
                .when(couponService).deactivateCoupon(couponId);

        mockMvc.perform(delete("/admin/coupons/{id}", couponId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Coupon is already deactivated."));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Customer: Get Active Coupons
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void getActiveCoupons_authenticated_returns200() throws Exception {
        when(couponService.getActiveCoupons())
                .thenReturn(List.of(sampleCoupon(UUID.randomUUID())));

        mockMvc.perform(get("/coupons/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getActiveCoupons_unauthenticated_returns403() throws Exception {
        mockMvc.perform(get("/coupons/active"))
                .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Customer: Validate Coupon
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void validateCoupon_validCode_returns200() throws Exception {
        CouponValidationResponseDto response = new CouponValidationResponseDto(
                true, "SAVE20", BigDecimal.valueOf(100), "Coupon applied successfully!"
        );

        when(couponService.validateCoupon(eq("SAVE20"), any(BigDecimal.class)))
                .thenReturn(response);

        mockMvc.perform(get("/coupons/validate")
                        .param("code", "SAVE20")
                        .param("orderAmount", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(100))
                .andExpect(jsonPath("$.code").value("SAVE20"));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void validateCoupon_invalidCode_returns200WithFalse() throws Exception {
        CouponValidationResponseDto response = new CouponValidationResponseDto(
                false, "NONEXIST", BigDecimal.ZERO, "Coupon code not found."
        );

        when(couponService.validateCoupon(eq("NONEXIST"), any(BigDecimal.class)))
                .thenReturn(response);

        mockMvc.perform(get("/coupons/validate")
                        .param("code", "NONEXIST")
                        .param("orderAmount", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Coupon code not found."));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Customer: Get Coupon by Code
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void getCouponByCode_authenticated_returns200() throws Exception {
        UUID couponId = UUID.randomUUID();
        when(couponService.getCouponByCode("SAVE20")).thenReturn(sampleCoupon(couponId));

        mockMvc.perform(get("/coupons/{code}", "SAVE20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SAVE20"));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void getCouponByCode_notFound_returns404() throws Exception {
        when(couponService.getCouponByCode("UNKNOWN"))
                .thenThrow(new ResourceNotFoundException("Coupon", "code", "UNKNOWN"));

        mockMvc.perform(get("/coupons/{code}", "UNKNOWN"))
                .andExpect(status().isNotFound());
    }
}
