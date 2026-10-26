package com.craveflow.controller;

import com.craveflow.dto.AuthResponse;
import com.craveflow.dto.RegisterRequest;
import com.craveflow.service.AuthService;
import com.craveflow.service.RestaurantService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CorsIntegrationTests {

    private static final String VERCEL_ORIGIN = "https://crave-flow-seven.vercel.app";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private RestaurantService restaurantService;

    @Test
    @DisplayName("Preflight OPTIONS for /auth/register from Vercel origin must return 200 with CORS headers")
    void preflightRegister_fromVercelOrigin_returns200AndCorsHeaders() throws Exception {
        mockMvc.perform(options("/auth/register")
                        .header("Origin", VERCEL_ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", VERCEL_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    @DisplayName("Actual POST signup request from Vercel origin must succeed with CORS header")
    void postSignup_fromVercelOrigin_returns201AndCorsHeader() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "Jane Doe",
                "janedoe@example.com",
                "Password123!",
                null
        );

        AuthResponse authResponse = new AuthResponse(
                UUID.randomUUID(),
                "Jane Doe",
                "janedoe@example.com",
                "CUSTOMER",
                "jwt.access.token",
                "jwt.refresh.token"
        );

        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/auth/register")
                        .header("Origin", VERCEL_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", VERCEL_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    @DisplayName("Preflight OPTIONS for /restaurants from Vercel origin must return 200 with CORS headers")
    void preflightRestaurants_fromVercelOrigin_returns200AndCorsHeaders() throws Exception {
        mockMvc.perform(options("/restaurants")
                        .header("Origin", VERCEL_ORIGIN)
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", VERCEL_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("GET")))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    @DisplayName("Preflight OPTIONS for protected endpoint /orders from Vercel origin must return 200")
    void preflightOrders_fromVercelOrigin_returns200() throws Exception {
        mockMvc.perform(options("/orders")
                        .header("Origin", VERCEL_ORIGIN)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", VERCEL_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    @DisplayName("Preflight OPTIONS from unauthorized origin must NOT return Access-Control-Allow-Origin")
    void preflight_fromUnauthorizedOrigin_doesNotAllow() throws Exception {
        mockMvc.perform(options("/auth/register")
                        .header("Origin", "https://unauthorized-malicious-site.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
