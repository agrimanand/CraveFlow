package com.craveflow.controller;

import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.service.RestaurantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestaurantControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RestaurantService restaurantService;

    private RestaurantResponse sampleRestaurant() {
        return new RestaurantResponse(
                UUID.randomUUID(),
                "The Burger House",
                "Juicy burgers",
                "logo.jpg",
                "cover.jpg",
                new BigDecimal("4.8"),
                2400,
                new BigDecimal("30"),
                25,
                30,
                1.8,
                "₹₹",
                true,
                false,
                List.of("Burgers", "American"),
                true,
                "20% OFF"
        );
    }

    private PagedResponse<RestaurantResponse> samplePage() {
        return new PagedResponse<>(
                List.of(sampleRestaurant()),
                0, 12, 1, 1, false
        );
    }

    @Test
    void getRestaurants_returnsPagedResponse() throws Exception {
        when(restaurantService.getRestaurants(any(), anyInt(), anyInt(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(samplePage());

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].name").value("The Burger House"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void getRestaurants_withPagination() throws Exception {
        when(restaurantService.getRestaurants(null, 1, 6, null, null, null, null, null, null, null, null, null))
                .thenReturn(new PagedResponse<>(Collections.emptyList(), 1, 6, 0, 0, false));

        mockMvc.perform(get("/restaurants?page=1&size=6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(6));
    }

    @Test
    void getRestaurants_withRatingFilter() throws Exception {
        when(restaurantService.getRestaurants(any(), anyInt(), anyInt(), any(), eq(new BigDecimal("4.5")), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(samplePage());

        mockMvc.perform(get("/restaurants?rating=4.5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void getRestaurants_withSort() throws Exception {
        when(restaurantService.getRestaurants(any(), anyInt(), anyInt(), eq("fastest"), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(samplePage());

        mockMvc.perform(get("/restaurants?sort=fastest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void searchRestaurants_returnsResults() throws Exception {
        when(restaurantService.searchRestaurants(eq("burger"), anyInt(), anyInt()))
                .thenReturn(samplePage());

        mockMvc.perform(get("/restaurants/search?query=burger"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("The Burger House"));
    }

    @Test
    void searchRestaurants_emptyResult() throws Exception {
        when(restaurantService.searchRestaurants(eq("xyz"), anyInt(), anyInt()))
                .thenReturn(new PagedResponse<>(Collections.emptyList(), 0, 12, 0, 0, false));

        mockMvc.perform(get("/restaurants/search?query=xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void getRestaurantById_returnsDetailResponse() throws Exception {
        RestaurantDetailResponse detail = new RestaurantDetailResponse(
                UUID.randomUUID(),
                "The Burger House",
                "Juicy burgers",
                "logo.jpg",
                "cover.jpg",
                new BigDecimal("4.8"),
                2400,
                new BigDecimal("30"),
                25,
                30,
                1.8,
                "₹₹",
                true,
                "42, MG Road, Indiranagar, Bangalore 560038",
                "11:00 AM - 11:00 PM (Mon-Sun)",
                "+911234567890",
                List.of("Burgers"),
                true,
                "20% OFF"
        );
        when(restaurantService.getRestaurantById(any(UUID.class))).thenReturn(detail);

        mockMvc.perform(get("/restaurants/" + UUID.randomUUID()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("The Burger House"))
                .andExpect(jsonPath("$.rating").value(4.8))
                .andExpect(jsonPath("$.address").value("42, MG Road, Indiranagar, Bangalore 560038"))
                .andExpect(jsonPath("$.openingHours").value("11:00 AM - 11:00 PM (Mon-Sun)"));
    }

    @Test
    void getRestaurantById_invalidUuidReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/restaurants/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ── Pagination validation ──────────────────────────────────────────────

    @Test
    void getRestaurants_negativePageReturns400() throws Exception {
        mockMvc.perform(get("/restaurants?page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void getRestaurants_zeroSizeReturns400() throws Exception {
        mockMvc.perform(get("/restaurants?size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void getRestaurants_sizeExceedingMaxReturns400() throws Exception {
        mockMvc.perform(get("/restaurants?size=101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void getRestaurants_validBoundaryPagination() throws Exception {
        when(restaurantService.getRestaurants(any(), eq(0), eq(100), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PagedResponse<>(Collections.emptyList(), 0, 100, 0, 0, false));

        mockMvc.perform(get("/restaurants?page=0&size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void searchRestaurants_negativePageReturns400() throws Exception {
        mockMvc.perform(get("/restaurants/search?query=burger&page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void searchRestaurants_sizeExceedingMaxReturns400() throws Exception {
        mockMvc.perform(get("/restaurants/search?query=burger&size=200"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}

