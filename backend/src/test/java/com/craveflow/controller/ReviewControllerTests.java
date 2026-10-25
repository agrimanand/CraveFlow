package com.craveflow.controller;

import com.craveflow.dto.CreateReviewRequest;
import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.ReviewResponseDto;
import com.craveflow.dto.UpdateReviewRequest;
import com.craveflow.service.ReviewService;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReviewService reviewService;

    private ReviewResponseDto sampleReview(UUID reviewId) {
        return new ReviewResponseDto(
                reviewId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Alice",
                UUID.randomUUID(),
                "Burger House",
                5,
                "Amazing taste!",
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void createReview_authenticatedCustomer_returns201() throws Exception {
        UUID reviewId = UUID.randomUUID();
        CreateReviewRequest request = new CreateReviewRequest(UUID.randomUUID(), 5, "Delicious!");

        when(reviewService.createReview(eq("alice@test.com"), any(CreateReviewRequest.class)))
                .thenReturn(sampleReview(reviewId));

        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(reviewId.toString()))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.customerName").value("Alice"));
    }

    @Test
    void createReview_unauthenticated_returns403() throws Exception {
        CreateReviewRequest request = new CreateReviewRequest(UUID.randomUUID(), 5, "Delicious!");

        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void createReview_invalidRating_returns400() throws Exception {
        CreateReviewRequest request = new CreateReviewRequest(UUID.randomUUID(), 7, "Too high");

        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rating").exists());
    }

    @Test
    void getRestaurantReviews_publicAccess_returns200() throws Exception {
        UUID restaurantId = UUID.randomUUID();
        PagedResponse<ReviewResponseDto> paged = new PagedResponse<>(
                List.of(sampleReview(UUID.randomUUID())), 0, 10, 1, 1, false
        );

        when(reviewService.getRestaurantReviews(eq(restaurantId), anyInt(), anyInt()))
                .thenReturn(paged);

        mockMvc.perform(get("/restaurants/{restaurantId}/reviews", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void updateReview_authenticatedAuthor_returns200() throws Exception {
        UUID reviewId = UUID.randomUUID();
        UpdateReviewRequest req = new UpdateReviewRequest(4, "Updated comment");

        when(reviewService.updateReview(eq("alice@test.com"), eq(reviewId), any(UpdateReviewRequest.class)))
                .thenReturn(sampleReview(reviewId));

        mockMvc.perform(patch("/reviews/{id}", reviewId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reviewId.toString()));
    }

    @Test
    @WithMockUser(username = "alice@test.com", roles = {"CUSTOMER"})
    void deleteReview_authenticatedAuthor_returns204() throws Exception {
        UUID reviewId = UUID.randomUUID();
        doNothing().when(reviewService).deleteReview(eq("alice@test.com"), eq(reviewId));

        mockMvc.perform(delete("/reviews/{id}", reviewId))
                .andExpect(status().isNoContent());
    }
}
