package com.craveflow.controller;

import com.craveflow.dto.*;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import com.craveflow.service.CatalogSeederService;
import com.craveflow.service.OrderService;
import com.craveflow.service.RestaurantService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RestaurantRepository restaurantRepository;

    @MockBean
    private OrderRepository orderRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private DeliveryPartnerRepository deliveryPartnerRepository;

    @MockBean
    private OrderMapper orderMapper;

    @MockBean
    private OrderService orderService;

    @MockBean
    private CatalogSeederService catalogSeederService;

    @MockBean
    private RestaurantService restaurantService;

    private User adminUser;
    private User ownerUser;
    private User otherOwnerUser;
    private Restaurant ownerRestaurant;
    private Restaurant otherRestaurant;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .name("Platform Admin")
                .email("admin@test.com")
                .passwordHash("hashed")
                .role(Role.ADMIN)
                .isActive(true)
                .build();
        adminUser.setId(UUID.randomUUID());

        ownerUser = User.builder()
                .name("Restaurant Owner")
                .email("owner@test.com")
                .passwordHash("hashed")
                .role(Role.RESTAURANT_OWNER)
                .isActive(true)
                .build();
        ownerUser.setId(UUID.randomUUID());

        otherOwnerUser = User.builder()
                .name("Other Owner")
                .email("other@test.com")
                .passwordHash("hashed")
                .role(Role.RESTAURANT_OWNER)
                .isActive(true)
                .build();
        otherOwnerUser.setId(UUID.randomUUID());

        ownerRestaurant = Restaurant.builder()
                .name("Spice Haven")
                .address("123 Food Street")
                .owner(ownerUser)
                .isOpen(true)
                .isActive(true)
                .build();
        ownerRestaurant.setId(UUID.randomUUID());

        otherRestaurant = Restaurant.builder()
                .name("Burger Planet")
                .address("456 Burger Avenue")
                .owner(otherOwnerUser)
                .isOpen(true)
                .isActive(true)
                .build();
        otherRestaurant.setId(UUID.randomUUID());
    }

    // ── Platform-Wide Dashboard (/admin/dashboard) ──────────────────────────

    @Test
    @DisplayName("Admin can view platform dashboard")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getDashboard_asAdmin_returns200() throws Exception {
        when(restaurantRepository.count()).thenReturn(10L);
        when(orderRepository.count()).thenReturn(50L);
        when(userRepository.count()).thenReturn(100L);
        when(deliveryPartnerRepository.count()).thenReturn(5L);
        when(orderRepository.findTop20ByOrderByPlacedAtDesc()).thenReturn(Collections.emptyList());
        when(orderRepository.calculateTotalRevenue(OrderStatus.CANCELLED)).thenReturn(new BigDecimal("15000.00"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRestaurants").value(10))
                .andExpect(jsonPath("$.totalOrders").value(50));
    }

    @Test
    @DisplayName("Restaurant Owner is forbidden from platform dashboard")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getDashboard_asOwner_returns403() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Customer is forbidden from platform dashboard")
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void getDashboard_asCustomer_returns403() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Unauthenticated request is forbidden from platform dashboard")
    void getDashboard_unauthenticated_returns403() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    // ── Platform-Wide Orders (/admin/orders) ─────────────────────────────────

    @Test
    @DisplayName("Admin can view all platform orders")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getAllOrders_asAdmin_returns200() throws Exception {
        PagedResponse<OrderSummaryResponseDto> paged = new PagedResponse<>(
                Collections.emptyList(), 0, 20, 0, 0, true
        );
        when(orderService.getAllOrders(0, 20)).thenReturn(paged);

        mockMvc.perform(get("/admin/orders?page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    @DisplayName("Restaurant Owner cannot access platform-wide orders")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getAllOrders_asOwner_returns403() throws Exception {
        mockMvc.perform(get("/admin/orders?page=0&size=20"))
                .andExpect(status().isForbidden());
    }

    // ── Catalog Seeding (/admin/catalog/seed) ────────────────────────────────

    @Test
    @DisplayName("Admin can seed catalog")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void seedCatalog_asAdmin_returns200() throws Exception {
        when(catalogSeederService.seedCatalog()).thenReturn(new CatalogSeedResultDto(18, 0, 120, 0, "Catalog seeded successfully"));

        mockMvc.perform(post("/admin/catalog/seed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantsInserted").value(18));
    }

    @Test
    @DisplayName("Restaurant Owner cannot trigger catalog seed")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void seedCatalog_asOwner_returns403() throws Exception {
        mockMvc.perform(post("/admin/catalog/seed"))
                .andExpect(status().isForbidden());
    }

    // ── Restaurant Dashboard Stats (/admin/dashboard-stats) ─────────────────

    @Test
    @DisplayName("Restaurant Owner can view stats for own restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getDashboardStats_asOwner_ownRestaurant_returns200() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findById(ownerRestaurant.getId())).thenReturn(Optional.of(ownerRestaurant));
        when(orderRepository.countByRestaurantId(ownerRestaurant.getId())).thenReturn(25L);
        when(orderRepository.calculateRestaurantRevenue(eq(ownerRestaurant.getId()), any())).thenReturn(new BigDecimal("5000.00"));

        mockMvc.perform(get("/admin/dashboard-stats?restaurantId=" + ownerRestaurant.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantName").value("Spice Haven"))
                .andExpect(jsonPath("$.totalOrders").value(25))
                .andExpect(jsonPath("$.totalRevenue").value(5000.00));
    }

    @Test
    @DisplayName("Restaurant Owner viewing stats with no restaurantId defaults to owned restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getDashboardStats_asOwner_defaultRestaurant_returns200() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findByOwnerId(ownerUser.getId())).thenReturn(List.of(ownerRestaurant));
        when(orderRepository.countByRestaurantId(ownerRestaurant.getId())).thenReturn(10L);

        mockMvc.perform(get("/admin/dashboard-stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantName").value("Spice Haven"))
                .andExpect(jsonPath("$.totalOrders").value(10));
    }

    @Test
    @DisplayName("Restaurant Owner cannot view stats for another restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getDashboardStats_asOwner_otherRestaurant_returns403() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findById(otherRestaurant.getId())).thenReturn(Optional.of(otherRestaurant));

        mockMvc.perform(get("/admin/dashboard-stats?restaurantId=" + otherRestaurant.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied: You are not authorized to view metrics for this restaurant."));
    }

    @Test
    @DisplayName("Admin can view stats for any restaurant or all restaurants")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getDashboardStats_asAdmin_returns200() throws Exception {
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(adminUser));
        when(orderRepository.count()).thenReturn(100L);
        when(orderRepository.calculateTotalRevenue(any())).thenReturn(new BigDecimal("25000.00"));

        mockMvc.perform(get("/admin/dashboard-stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantName").value("All Platform Restaurants"))
                .andExpect(jsonPath("$.totalOrders").value(100));
    }

    // ── Detailed Orders (/admin/orders-detailed) ─────────────────────────────

    @Test
    @DisplayName("Restaurant Owner can view detailed orders for own restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getOrdersDetailed_asOwner_ownRestaurant_returns200() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findById(ownerRestaurant.getId())).thenReturn(Optional.of(ownerRestaurant));
        when(orderRepository.findByRestaurantIdDetailed(eq(ownerRestaurant.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/admin/orders-detailed?restaurantId=" + ownerRestaurant.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("Restaurant Owner viewing detailed orders with no restaurantId defaults to owned restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getOrdersDetailed_asOwner_defaultRestaurant_returns200() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findByOwnerId(ownerUser.getId())).thenReturn(List.of(ownerRestaurant));
        when(orderRepository.findByRestaurantIdDetailed(eq(ownerRestaurant.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/admin/orders-detailed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("Restaurant Owner cannot view detailed orders for another restaurant")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getOrdersDetailed_asOwner_otherRestaurant_returns403() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findById(otherRestaurant.getId())).thenReturn(Optional.of(otherRestaurant));

        mockMvc.perform(get("/admin/orders-detailed?restaurantId=" + otherRestaurant.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied: Unauthorized access to restaurant orders."));
    }

    @Test
    @DisplayName("Admin can view detailed orders for any restaurant or all restaurants")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getOrdersDetailed_asAdmin_returns200() throws Exception {
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(adminUser));
        when(orderRepository.findAllDetailed(any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/admin/orders-detailed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // ── Accessible Restaurants (/admin/restaurants/summary) ─────────────────

    @Test
    @DisplayName("Restaurant Owner gets only owned restaurants in summary")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void getAccessibleRestaurants_asOwner_returnsOwnedOnly() throws Exception {
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(ownerUser));
        when(restaurantRepository.findByOwnerId(ownerUser.getId())).thenReturn(List.of(ownerRestaurant));

        mockMvc.perform(get("/admin/restaurants/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Spice Haven"));
    }

    @Test
    @DisplayName("Admin gets all restaurants in summary")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void getAccessibleRestaurants_asAdmin_returnsAll() throws Exception {
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(adminUser));
        when(restaurantRepository.findAll()).thenReturn(List.of(ownerRestaurant, otherRestaurant));

        mockMvc.perform(get("/admin/restaurants/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ── Role Assignment (/admin/users/{userId}/assign-role) ──────────────────

    @Test
    @DisplayName("Restaurant Owner cannot assign roles to users")
    @WithMockUser(username = "owner@test.com", roles = {"RESTAURANT_OWNER"})
    void assignRole_asOwner_returns403() throws Exception {
        Map<String, String> body = Map.of("role", "ADMIN");

        mockMvc.perform(post("/admin/users/" + UUID.randomUUID() + "/assign-role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Customer cannot access any admin endpoint")
    @WithMockUser(username = "customer@test.com", roles = {"CUSTOMER"})
    void accessAdminEndpoints_asCustomer_returns403() throws Exception {
        mockMvc.perform(get("/admin/orders-detailed"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard-stats"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/restaurants/summary"))
                .andExpect(status().isForbidden());
    }
}
