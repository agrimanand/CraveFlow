package com.craveflow.controller;

import com.craveflow.dto.FavoriteResponseDto;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.service.FavoriteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FavoriteControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FavoriteService favoriteService;

    private FavoriteResponseDto sampleFavorite(UUID id, UUID restaurantId) {
        return new FavoriteResponseDto(
                id, restaurantId,
                "Pizza Palace", "logo.png",
                BigDecimal.valueOf(4.5), 120,
                BigDecimal.valueOf(30), true,
                List.of("Italian", "Pizza"),
                Instant.now()
        );
    }

    // ══════════════════════════════════════════════════════════════════════
    // Add Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void addFavorite_authenticated_returns201() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        UUID favId = UUID.randomUUID();

        when(favoriteService.addFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenReturn(sampleFavorite(favId, restaurantId));

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(favId.toString()))
                .andExpect(jsonPath("$.restaurantName").value("Pizza Palace"));
    }

    @Test
    void addFavorite_unauthenticated_returns403() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "delivery@test.com", roles = {"DELIVERY_PARTNER"})
    void addFavorite_deliveryPartner_returns403() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void addFavorite_duplicate_returns400() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.addFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenThrow(new BadRequestException("Restaurant is already in your favorites."));

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Restaurant is already in your favorites."));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void addFavorite_restaurantNotFound_returns404() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.addFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenThrow(new ResourceNotFoundException("Restaurant", "id", restaurantId));

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isNotFound());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Remove Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void removeFavorite_authenticated_returns204() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        doNothing().when(favoriteService).removeFavorite(eq("alice@test.com"), eq(restaurantId));

        mockMvc.perform(delete("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isNoContent());
    }

    @Test
    void removeFavorite_unauthenticated_returns403() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        mockMvc.perform(delete("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void removeFavorite_notFound_returns404() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        doThrow(new ResourceNotFoundException("Favorite", "restaurantId", restaurantId))
                .when(favoriteService).removeFavorite(eq("alice@test.com"), eq(restaurantId));

        mockMvc.perform(delete("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isNotFound());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Get User Favorites
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getUserFavorites_authenticated_returns200() throws Exception {
        when(favoriteService.getUserFavorites(eq("alice@test.com")))
                .thenReturn(List.of(
                        sampleFavorite(UUID.randomUUID(), UUID.randomUUID()),
                        sampleFavorite(UUID.randomUUID(), UUID.randomUUID())
                ));

        mockMvc.perform(get("/favorites"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].restaurantName").value("Pizza Palace"));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void getUserFavorites_empty_returns200() throws Exception {
        when(favoriteService.getUserFavorites(eq("alice@test.com")))
                .thenReturn(List.of());

        mockMvc.perform(get("/favorites"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getUserFavorites_unauthenticated_returns403() throws Exception {
        mockMvc.perform(get("/favorites"))
                .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Check Favorite Status
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void isFavorite_true_returns200() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.isFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenReturn(true);

        mockMvc.perform(get("/favorites/{restaurantId}/status", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFavorite").value(true));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void isFavorite_false_returns200() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.isFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenReturn(false);

        mockMvc.perform(get("/favorites/{restaurantId}/status", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFavorite").value(false));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Toggle Favorite
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void toggleFavorite_adds_returns201() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        UUID favId = UUID.randomUUID();

        when(favoriteService.toggleFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenReturn(sampleFavorite(favId, restaurantId));

        mockMvc.perform(post("/favorites/{restaurantId}/toggle", restaurantId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(favId.toString()))
                .andExpect(jsonPath("$.restaurantName").value("Pizza Palace"));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void toggleFavorite_removes_returns204() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.toggleFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenReturn(null);

        mockMvc.perform(post("/favorites/{restaurantId}/toggle", restaurantId))
                .andExpect(status().isNoContent());
    }

    @Test
    void toggleFavorite_unauthenticated_returns403() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        mockMvc.perform(post("/favorites/{restaurantId}/toggle", restaurantId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void toggleFavorite_restaurantNotFound_returns404() throws Exception {
        UUID restaurantId = UUID.randomUUID();

        when(favoriteService.toggleFavorite(eq("alice@test.com"), eq(restaurantId)))
                .thenThrow(new ResourceNotFoundException("Restaurant", "id", restaurantId));

        mockMvc.perform(post("/favorites/{restaurantId}/toggle", restaurantId))
                .andExpect(status().isNotFound());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Admin Access
    // ══════════════════════════════════════════════════════════════════════

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void addFavorite_admin_returns201() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        UUID favId = UUID.randomUUID();

        when(favoriteService.addFavorite(eq("admin@test.com"), eq(restaurantId)))
                .thenReturn(sampleFavorite(favId, restaurantId));

        mockMvc.perform(post("/favorites/{restaurantId}", restaurantId))
                .andExpect(status().isCreated());
    }
}
