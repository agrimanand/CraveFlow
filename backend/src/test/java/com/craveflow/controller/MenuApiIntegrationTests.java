package com.craveflow.controller;

import com.craveflow.entity.FoodCategory;
import com.craveflow.entity.FoodItem;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.repository.FoodCategoryRepository;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the restaurant detail and menu endpoints.
 * Fixtures are created per test against the in-memory H2 database and rolled back afterwards,
 * so these tests do not depend on (or leave behind) any application data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MenuApiIntegrationTests {

    private static final String SMASH_CUSTOMIZATIONS = """
            [
              {"id":"sauce","name":"Choose your sauce","type":"radio","required":true,
               "options":[{"id":"house","name":"House Sauce","price":0},
                          {"id":"spicy","name":"Spicy Mayo","price":0}]},
              {"id":"extras","name":"Extras","type":"checkbox","required":false,
               "options":[{"id":"cheese","name":"Extra Cheese","price":40}]}
            ]
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private FoodCategoryRepository foodCategoryRepository;

    @Autowired
    private FoodItemRepository foodItemRepository;

    private Restaurant burgerHouse;
    private Restaurant pizzaNapoli;
    private FoodCategory burgersCategory;
    private FoodCategory sidesCategory;
    private FoodItem smashBurger;
    private FoodItem margheritaFromOtherRestaurant;

    @BeforeEach
    void setUp() {
        User owner = userRepository.saveAndFlush(User.builder()
                .name("Restaurant Owner")
                .email("owner-%s@craveflow.test".formatted(UUID.randomUUID()))
                .passwordHash("not-a-real-hash")
                .role(Role.RESTAURANT_OWNER)
                .build());

        burgerHouse = restaurantRepository.saveAndFlush(Restaurant.builder()
                .name("The Burger House")
                .description("Juicy handcrafted burgers")
                .logo("logo.jpg")
                .coverImage("cover.jpg")
                .phone("+911234567890")
                .address("42, MG Road, Indiranagar, Bangalore 560038")
                .openingHours("11:00 AM - 11:00 PM (Mon-Sun)")
                .rating(new BigDecimal("4.8"))
                .reviewCount(2400)
                .deliveryFee(new BigDecimal("30.00"))
                .estimatedDeliveryMin(25)
                .estimatedDeliveryMax(30)
                .priceRange("$$")
                .hasOffer(true)
                .offerText("20% OFF up to 100")
                .owner(owner)
                .build());

        pizzaNapoli = restaurantRepository.saveAndFlush(Restaurant.builder()
                .name("Pizza Napoli")
                .address("15, Church Street, Bangalore 560001")
                .priceRange("$$")
                .owner(owner)
                .build());

        burgersCategory = foodCategoryRepository.saveAndFlush(FoodCategory.builder()
                .restaurant(burgerHouse)
                .name("Burgers")
                .displayOrder(1)
                .build());

        sidesCategory = foodCategoryRepository.saveAndFlush(FoodCategory.builder()
                .restaurant(burgerHouse)
                .name("Sides")
                .displayOrder(2)
                .build());

        // Has no items, so it must not surface in the menu response.
        foodCategoryRepository.saveAndFlush(FoodCategory.builder()
                .restaurant(burgerHouse)
                .name("Seasonal Specials")
                .displayOrder(3)
                .build());

        smashBurger = foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(burgerHouse)
                .category(burgersCategory)
                .name("Classic Smash Burger")
                .description("Double beef patty with caramelized onions")
                .image("smash.jpg")
                .price(new BigDecimal("299.00"))
                .isBestseller(true)
                .rating(new BigDecimal("4.9"))
                .ingredients("Beef patty, Cheddar cheese, Brioche bun, House sauce")
                .customizationsJson(SMASH_CUSTOMIZATIONS)
                .build());

        foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(burgerHouse)
                .category(burgersCategory)
                .name("Veggie Supreme Burger")
                .description("Crispy paneer patty with chipotle sauce")
                .price(new BigDecimal("249.00"))
                .isVegetarian(true)
                .build());

        foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(burgerHouse)
                .category(sidesCategory)
                .name("Truffle Fries")
                .description("Golden fries tossed in truffle oil")
                .price(new BigDecimal("179.00"))
                .build());

        // Unavailable: must be filtered out of every menu response.
        foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(burgerHouse)
                .category(sidesCategory)
                .name("Sold Out Shake")
                .description("Temporarily unavailable")
                .price(new BigDecimal("149.00"))
                .isAvailable(false)
                .build());

        margheritaFromOtherRestaurant = foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(pizzaNapoli)
                .name("Margherita")
                .description("San Marzano tomatoes and mozzarella")
                .price(new BigDecimal("349.00"))
                .build());
    }

    // ── 1. Restaurant detail ───────────────────────────────────────────────

    @Test
    void getRestaurantById_returnsFullDetail() throws Exception {
        mockMvc.perform(get("/restaurants/{id}", burgerHouse.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(burgerHouse.getId().toString()))
                .andExpect(jsonPath("$.name").value("The Burger House"))
                .andExpect(jsonPath("$.rating").value(4.8))
                .andExpect(jsonPath("$.reviewCount").value(2400))
                .andExpect(jsonPath("$.address").value("42, MG Road, Indiranagar, Bangalore 560038"))
                .andExpect(jsonPath("$.openingHours").value("11:00 AM - 11:00 PM (Mon-Sun)"))
                .andExpect(jsonPath("$.estimatedDeliveryMin").value(25))
                .andExpect(jsonPath("$.estimatedDeliveryMax").value(30))
                .andExpect(jsonPath("$.isOpen").value(true))
                .andExpect(jsonPath("$.hasOffer").value(true))
                .andExpect(jsonPath("$.offerText").value("20% OFF up to 100"));
    }

    // ── 2. Restaurant not found ────────────────────────────────────────────

    @Test
    void getRestaurantById_unknownIdReturns404() throws Exception {
        mockMvc.perform(get("/restaurants/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ── 3. Menu returns 200 ────────────────────────────────────────────────

    @Test
    void getMenu_returnsRestaurantIdAndTotals() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu", burgerHouse.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantId").value(burgerHouse.getId().toString()))
                .andExpect(jsonPath("$.totalItems").value(3));
    }

    @Test
    void getMenu_unknownRestaurantReturns404() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // ── 4. Menu contains categories ────────────────────────────────────────

    @Test
    void getMenu_containsCategoriesOrderedByDisplayOrderAndSkipsEmptyOnes() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu", burgerHouse.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasSize(2)))
                .andExpect(jsonPath("$.categories[0].name").value("Burgers"))
                .andExpect(jsonPath("$.categories[1].name").value("Sides"))
                .andExpect(jsonPath("$.categories[*].name", not(hasItem("Seasonal Specials"))));
    }

    // ── 5. Menu contains food items ────────────────────────────────────────

    @Test
    void getMenu_containsAvailableItemsOnly() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu", burgerHouse.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0].items", hasSize(2)))
                .andExpect(jsonPath("$.categories[0].items[0].name").value("Classic Smash Burger"))
                .andExpect(jsonPath("$.categories[0].items[0].price").value(299.00))
                .andExpect(jsonPath("$.categories[0].items[0].isBestseller").value(true))
                .andExpect(jsonPath("$.categories[0].items[1].isVegetarian").value(true))
                .andExpect(jsonPath("$.categories[1].items", hasSize(1)))
                .andExpect(jsonPath("$.categories[1].items[0].name").value("Truffle Fries"))
                .andExpect(jsonPath("$..items[*].name", not(hasItem("Sold Out Shake"))));
    }

    @Test
    void getMenu_excludesItemsFromOtherRestaurants() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu", burgerHouse.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..items[*].name", not(hasItem("Margherita"))));
    }

    // ── 6. Menu search ─────────────────────────────────────────────────────

    @Test
    void searchMenu_matchesItemNameCaseInsensitively() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "BURGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.categories", hasSize(1)))
                .andExpect(jsonPath("$.categories[0].name").value("Burgers"));
    }

    @Test
    void searchMenu_matchesDescription() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "chipotle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.categories[0].items[0].name").value("Veggie Supreme Burger"));
    }

    @Test
    void searchMenu_matchesCategoryName() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "sides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.categories[0].items[0].name").value("Truffle Fries"));
    }

    @Test
    void searchMenu_isScopedToTheRequestedRestaurant() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "margherita"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    // ── 7. Search with no results ──────────────────────────────────────────

    @Test
    void searchMenu_noResultsReturnsEmptyCategories() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "sushi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.categories", hasSize(0)));
    }

    @Test
    void searchMenu_blankQueryReturns400() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId())
                        .param("query", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void searchMenu_missingQueryReturns400() throws Exception {
        mockMvc.perform(get("/restaurants/{id}/menu/search", burgerHouse.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ── 8. Category items ──────────────────────────────────────────────────

    @Test
    void getCategoryItems_returnsAvailableItemsForThatCategory() throws Exception {
        mockMvc.perform(get("/restaurants/{restaurantId}/menu/category/{categoryId}",
                        burgerHouse.getId(), sidesCategory.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sidesCategory.getId().toString()))
                .andExpect(jsonPath("$.name").value("Sides"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name").value("Truffle Fries"));
    }

    @Test
    void getCategoryItems_categoryFromAnotherRestaurantReturns404() throws Exception {
        mockMvc.perform(get("/restaurants/{restaurantId}/menu/category/{categoryId}",
                        pizzaNapoli.getId(), burgersCategory.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ── 9. Food item detail ────────────────────────────────────────────────

    @Test
    void getFoodItemDetail_returnsIngredientsAndCustomizations() throws Exception {
        mockMvc.perform(get("/restaurants/{restaurantId}/menu/items/{itemId}",
                        burgerHouse.getId(), smashBurger.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(smashBurger.getId().toString()))
                .andExpect(jsonPath("$.name").value("Classic Smash Burger"))
                .andExpect(jsonPath("$.price").value(299.00))
                .andExpect(jsonPath("$.categoryName").value("Burgers"))
                .andExpect(jsonPath("$.restaurantId").value(burgerHouse.getId().toString()))
                .andExpect(jsonPath("$.restaurantName").value("The Burger House"))
                .andExpect(jsonPath("$.ingredients", hasSize(4)))
                .andExpect(jsonPath("$.ingredients[0]").value("Beef patty"))
                .andExpect(jsonPath("$.customizations", hasSize(2)))
                .andExpect(jsonPath("$.customizations[0].id").value("sauce"))
                .andExpect(jsonPath("$.customizations[0].type").value("radio"))
                .andExpect(jsonPath("$.customizations[0].required").value(true))
                .andExpect(jsonPath("$.customizations[0].options", hasSize(2)))
                .andExpect(jsonPath("$.customizations[1].options[0].name").value("Extra Cheese"))
                .andExpect(jsonPath("$.customizations[1].options[0].price").value(40));
    }

    @Test
    void getFoodItemDetail_itemWithoutCustomizationsReturnsEmptyLists() throws Exception {
        FoodItem plain = foodItemRepository.saveAndFlush(FoodItem.builder()
                .restaurant(burgerHouse)
                .category(burgersCategory)
                .name("Plain Slider")
                .price(new BigDecimal("99.00"))
                .build());

        mockMvc.perform(get("/restaurants/{restaurantId}/menu/items/{itemId}",
                        burgerHouse.getId(), plain.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredients", hasSize(0)))
                .andExpect(jsonPath("$.customizations", hasSize(0)));
    }

    // ── 10. Cross-restaurant item access ───────────────────────────────────

    @Test
    void getFoodItem_fromAnotherRestaurantReturns404() throws Exception {
        mockMvc.perform(get("/restaurants/{restaurantId}/menu/items/{itemId}",
                        burgerHouse.getId(), margheritaFromOtherRestaurant.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getFoodItem_invalidUuidReturns400() throws Exception {
        mockMvc.perform(get("/restaurants/{restaurantId}/menu/items/not-a-uuid", burgerHouse.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
