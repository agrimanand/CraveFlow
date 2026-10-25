package com.craveflow.controller;

import com.craveflow.dto.RegisterDeliveryPartnerRequest;
import com.craveflow.dto.UpdateDeliveryPartnerStatusRequest;
import com.craveflow.entity.DeliveryPartner;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.enums.VehicleType;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class DeliveryPartnerControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DeliveryPartnerRepository deliveryPartnerRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private DeliveryPartner testPartner;

    @BeforeEach
    void setUp() {
        // Disable FK checks in H2 to allow cascading deletes despite seeder data
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        deliveryPartnerRepository.deleteAll();
        restaurantRepository.deleteAll();
        userRepository.deleteAll();
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");

        testUser = User.builder()
                .name("Delivery Guy")
                .email("delivery@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .phone("1112223333")
                .role(Role.DELIVERY_PARTNER)
                .build();
        testUser = userRepository.save(testUser);

        testPartner = DeliveryPartner.builder()
                .user(testUser)
                .vehicleType(VehicleType.BIKE)
                .vehicleNumber("DL123")
                .isOnline(true)
                .isAvailable(true)
                .currentLatitude(10.0)
                .currentLongitude(20.0)
                .rating(BigDecimal.valueOf(4.5))
                .totalDeliveries(10)
                .build();
        testPartner = deliveryPartnerRepository.save(testPartner);
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        deliveryPartnerRepository.deleteAll();
        restaurantRepository.deleteAll();
        userRepository.deleteAll();
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
    }

    @Test
    void shouldRegisterDeliveryPartner() throws Exception {
        RegisterDeliveryPartnerRequest request = new RegisterDeliveryPartnerRequest(
                "New Partner", "newpartner@example.com", "password123", "9998887777", VehicleType.CAR, "CAR456");

        mockMvc.perform(post("/auth/register/delivery-partner")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("New Partner"))
                .andExpect(jsonPath("$.email").value("newpartner@example.com"))
                .andExpect(jsonPath("$.vehicleType").value("CAR"))
                .andExpect(jsonPath("$.vehicleNumber").value("CAR456"));
    }

    @Test
    void shouldFailRegistrationIfEmailExists() throws Exception {
        RegisterDeliveryPartnerRequest request = new RegisterDeliveryPartnerRequest(
                "New Partner", "delivery@example.com", "password123", "9998887777", VehicleType.CAR, "CAR456");

        mockMvc.perform(post("/auth/register/delivery-partner")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "delivery@example.com", roles = "DELIVERY_PARTNER")
    void shouldGetProfile() throws Exception {
        mockMvc.perform(get("/delivery-partners/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Delivery Guy"))
                .andExpect(jsonPath("$.email").value("delivery@example.com"))
                .andExpect(jsonPath("$.vehicleType").value("BIKE"))
                .andExpect(jsonPath("$.isOnline").value(true));
    }

    @Test
    @WithMockUser(username = "other@example.com", roles = "CUSTOMER")
    void shouldFailToGetProfileIfCustomer() throws Exception {
        mockMvc.perform(get("/delivery-partners/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "delivery@example.com", roles = "DELIVERY_PARTNER")
    void shouldUpdateStatus() throws Exception {
        UpdateDeliveryPartnerStatusRequest request = new UpdateDeliveryPartnerStatusRequest(
                false, false, 15.0, 25.0);

        mockMvc.perform(patch("/delivery-partners/me/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isOnline").value(false))
                .andExpect(jsonPath("$.isAvailable").value(false))
                .andExpect(jsonPath("$.currentLatitude").value(15.0))
                .andExpect(jsonPath("$.currentLongitude").value(25.0));
    }
}
