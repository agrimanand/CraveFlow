package com.craveflow.config;

import com.craveflow.entity.*;
import com.craveflow.enums.DiscountType;
import com.craveflow.enums.Role;
import com.craveflow.enums.VehicleType;
import com.craveflow.repository.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DatabaseSeeder {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantCategoryRepository restaurantCategoryRepository;
    private final FoodCategoryRepository foodCategoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final AddressRepository addressRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    public void seed() {
        if (restaurantRepository.count() > 0) {
            log.info("Database already seeded ({} restaurants exist)", restaurantRepository.count());
            return;
        }

        log.info("Seeding database with default users, restaurants, food items, and coupons...");

        // ── Users ──────────────────────────────────────────────────────────────
        String defaultHashedPassword = passwordEncoder.encode("password123");

        User owner = userRepository.findByEmail("owner@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Restaurant Owner")
                        .email("owner@example.com")
                        .passwordHash(defaultHashedPassword)
                        .role(Role.RESTAURANT_OWNER)
                        .build()));

        User testCustomer = userRepository.findByEmail("testuser@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Test User")
                        .email("testuser@example.com")
                        .passwordHash(defaultHashedPassword)
                        .role(Role.CUSTOMER)
                        .build()));

        // Default address for customer
        if (addressRepository.findByUserId(testCustomer.getId()).isEmpty()) {
            addressRepository.save(Address.builder()
                    .user(testCustomer)
                    .label("Home")
                    .addressLine1("42 Park Avenue")
                    .city("Foodville")
                    .state("NY")
                    .postalCode("10001")
                    .latitude(40.7128)
                    .longitude(-74.0060)
                    .isDefault(true)
                    .build());
        }

        // Delivery Partner
        User deliveryUser = userRepository.findByEmail("delivery@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Rider Dave")
                        .email("delivery@example.com")
                        .passwordHash(defaultHashedPassword)
                        .phone("+1234567890")
                        .role(Role.DELIVERY_PARTNER)
                        .build()));

        if (deliveryPartnerRepository.findByUserId(deliveryUser.getId()).isEmpty()) {
            deliveryPartnerRepository.save(DeliveryPartner.builder()
                    .user(deliveryUser)
                    .vehicleType(VehicleType.BIKE)
                    .vehicleNumber("DL-01-AB-1234")
                    .isOnline(true)
                    .isAvailable(true)
                    .currentLatitude(40.7135)
                    .currentLongitude(-74.0040)
                    .rating(BigDecimal.valueOf(4.9))
                    .totalDeliveries(128)
                    .build());
        }

        // Admin User
        if (userRepository.findByEmail("admin@example.com").isEmpty()) {
            userRepository.save(User.builder()
                    .name("Admin User")
                    .email("admin@example.com")
                    .passwordHash(defaultHashedPassword)
                    .phone("+1987654321")
                    .role(Role.ADMIN)
                    .build());
        }

        // ── RestaurantCategory cuisine tags ────────────────────────────────────
        RestaurantCategory catBurgers  = saveCategory("Burgers",  "American burgers & fast food");
        RestaurantCategory catPizza    = saveCategory("Pizza",    "Italian pizzas");
        RestaurantCategory catAsian    = saveCategory("Asian",    "Asian street food & noodles");
        RestaurantCategory catIndian   = saveCategory("Indian",   "Indian curries & tandoori");
        RestaurantCategory catMexican  = saveCategory("Mexican",  "Mexican tacos & burritos");
        RestaurantCategory catSushi    = saveCategory("Sushi",    "Japanese sushi & rolls");
        RestaurantCategory catHealthy  = saveCategory("Healthy",  "Salads & healthy bowls");
        RestaurantCategory catDesserts = saveCategory("Desserts", "Cakes, pastries & gelato");
        RestaurantCategory catCoffee   = saveCategory("Coffee",   "Cafés & coffee shops");

        // ── Restaurants ────────────────────────────────────────────────────────
        Restaurant burgerKing = restaurantRepository.save(Restaurant.builder()
                .name("Burger King")
                .description("Home of the Whopper — flame-grilled burgers since 1954.")
                .address("123 Main St, Foodville")
                .latitude(40.7150)
                .longitude(-74.0020)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.5))
                .reviewCount(1200)
                .estimatedDeliveryMin(20)
                .estimatedDeliveryMax(30)
                .deliveryFee(BigDecimal.valueOf(2.99))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("20% OFF on all orders")
                .coverImage("https://images.unsplash.com/photo-1571091718767-18b5b1457add?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catBurgers))
                .build());

        Restaurant smashHouse = restaurantRepository.save(Restaurant.builder()
                .name("The Smash House")
                .description("Premium smash burgers with double patties and craft sauces.")
                .address("77 Patty Lane, Foodville")
                .latitude(40.7180)
                .longitude(-74.0050)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.7))
                .reviewCount(890)
                .estimatedDeliveryMin(25)
                .estimatedDeliveryMax(35)
                .deliveryFee(BigDecimal.valueOf(3.49))
                .priceRange("$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catBurgers))
                .build());

        Restaurant pizzaNapoli = restaurantRepository.save(Restaurant.builder()
                .name("Pizza Napoli")
                .description("Wood-fired Neapolitan pizzas with hand-stretched dough and imported cheese.")
                .address("15 Via Roma, Foodville")
                .latitude(40.7110)
                .longitude(-74.0090)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.7))
                .reviewCount(3200)
                .estimatedDeliveryMin(20)
                .estimatedDeliveryMax(25)
                .deliveryFee(BigDecimal.valueOf(2.49))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("Buy 1 Get 1 Free")
                .coverImage("https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catPizza))
                .build());

        Restaurant firedUpPizza = restaurantRepository.save(Restaurant.builder()
                .name("Fired Up Pizza")
                .description("Gourmet thin-crust pizzas with creative topping combinations.")
                .address("42 Crust Ave, Foodville")
                .latitude(40.7130)
                .longitude(-74.0080)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.5))
                .reviewCount(1900)
                .estimatedDeliveryMin(25)
                .estimatedDeliveryMax(30)
                .deliveryFee(BigDecimal.valueOf(3.99))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("₹100 OFF on ₹400+")
                .coverImage("https://images.unsplash.com/photo-1513104890138-7c749659a591?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catPizza))
                .build());

        Restaurant wokAndRoll = restaurantRepository.save(Restaurant.builder()
                .name("Wok & Roll")
                .description("Stir-fried noodles, dim sums, and authentic Asian street food.")
                .address("88 Noodle St, Foodville")
                .latitude(40.7140)
                .longitude(-74.0070)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.3))
                .reviewCount(2700)
                .estimatedDeliveryMin(20)
                .estimatedDeliveryMax(30)
                .deliveryFee(BigDecimal.valueOf(2.49))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("Flat ₹50 OFF")
                .coverImage("https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catAsian))
                .build());

        Restaurant dragonPalace = restaurantRepository.save(Restaurant.builder()
                .name("Dragon Palace")
                .description("Authentic Chinese cuisine — dumplings, Peking duck, and more.")
                .address("9 Jade Road, Foodville")
                .latitude(40.7160)
                .longitude(-74.0010)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.4))
                .reviewCount(1450)
                .estimatedDeliveryMin(30)
                .estimatedDeliveryMax(40)
                .deliveryFee(BigDecimal.valueOf(3.29))
                .priceRange("$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1563245372-f21724e3856d?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catAsian))
                .build());

        Restaurant spiceRoute = restaurantRepository.save(Restaurant.builder()
                .name("Spice Route")
                .description("Rich North Indian curries and tandoori specialties cooked in clay ovens.")
                .address("21 Curry Lane, Foodville")
                .latitude(40.7100)
                .longitude(-74.0030)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.5))
                .reviewCount(4100)
                .estimatedDeliveryMin(30)
                .estimatedDeliveryMax(40)
                .deliveryFee(BigDecimal.valueOf(3.49))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("₹75 OFF on ₹500+")
                .coverImage("https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catIndian))
                .build());

        Restaurant royalBiryani = restaurantRepository.save(Restaurant.builder()
                .name("Royal Biryani House")
                .description("Dum-cooked Hyderabadi biryanis with slow-marinated meats and aromatic rice.")
                .address("55 Biryani Blvd, Foodville")
                .latitude(40.7170)
                .longitude(-74.0040)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.8))
                .reviewCount(5200)
                .estimatedDeliveryMin(35)
                .estimatedDeliveryMax(45)
                .deliveryFee(BigDecimal.valueOf(3.99))
                .priceRange("$$")
                .hasOffer(true)
                .offerText("30% OFF up to ₹150")
                .coverImage("https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catIndian))
                .build());

        Restaurant tacoLoco = restaurantRepository.save(Restaurant.builder()
                .name("Taco Loco")
                .description("Street-style Mexican tacos and burritos with bold flavors.")
                .address("33 Fiesta St, Foodville")
                .latitude(40.7120)
                .longitude(-74.0055)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.4))
                .reviewCount(1500)
                .estimatedDeliveryMin(25)
                .estimatedDeliveryMax(30)
                .deliveryFee(BigDecimal.valueOf(2.99))
                .priceRange("$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1565299585323-38d6b0865b47?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catMexican))
                .build());

        Restaurant sushiMaster = restaurantRepository.save(Restaurant.builder()
                .name("Sushi Master")
                .description("Best sushi in town — crafted by classically trained Japanese chefs.")
                .address("456 Sushi St, Foodville")
                .latitude(40.7145)
                .longitude(-74.0085)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.8))
                .reviewCount(3400)
                .estimatedDeliveryMin(30)
                .estimatedDeliveryMax(45)
                .deliveryFee(BigDecimal.valueOf(4.99))
                .priceRange("$$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catSushi))
                .build());

        Restaurant sakuraSushi = restaurantRepository.save(Restaurant.builder()
                .name("Sakura Sushi")
                .description("Authentic Japanese sushi and sashimi prepared by trained chefs.")
                .address("12 Cherry Blossom Way, Foodville")
                .latitude(40.7138)
                .longitude(-74.0065)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.9))
                .reviewCount(1800)
                .estimatedDeliveryMin(30)
                .estimatedDeliveryMax(35)
                .deliveryFee(BigDecimal.valueOf(4.49))
                .priceRange("$$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1553621042-f6e147245754?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catSushi))
                .build());

        Restaurant greenBowl = restaurantRepository.save(Restaurant.builder()
                .name("Green Bowl")
                .description("Fresh, organic salads and smoothie bowls for the health-conscious.")
                .address("5 Wellness Ave, Foodville")
                .latitude(40.7155)
                .longitude(-74.0035)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.6))
                .reviewCount(980)
                .estimatedDeliveryMin(15)
                .estimatedDeliveryMax(20)
                .deliveryFee(BigDecimal.valueOf(1.99))
                .priceRange("$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catHealthy))
                .build());

        Restaurant dessertLab = restaurantRepository.save(Restaurant.builder()
                .name("Dessert Lab")
                .description("Artisan desserts, gelato, and freshly baked pastries.")
                .address("7 Sugar St, Foodville")
                .latitude(40.7125)
                .longitude(-74.0075)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.7))
                .reviewCount(1100)
                .estimatedDeliveryMin(20)
                .estimatedDeliveryMax(25)
                .deliveryFee(BigDecimal.valueOf(2.99))
                .priceRange("$$")
                .hasOffer(false)
                .coverImage("https://images.unsplash.com/photo-1551024601-bec78aea704b?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catDesserts))
                .build());

        Restaurant brewAndBite = restaurantRepository.save(Restaurant.builder()
                .name("Brew & Bite")
                .description("Specialty coffees, cold brews, and café-style snacks.")
                .address("3 Espresso Ln, Foodville")
                .latitude(40.7115)
                .longitude(-74.0045)
                .owner(owner)
                .rating(BigDecimal.valueOf(4.6))
                .reviewCount(860)
                .estimatedDeliveryMin(15)
                .estimatedDeliveryMax(20)
                .deliveryFee(BigDecimal.valueOf(1.99))
                .priceRange("$")
                .hasOffer(true)
                .offerText("Free delivery on orders over $15")
                .coverImage("https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=600&h=400&fit=crop&q=80")
                .isOpen(true)
                .categories(Set.of(catCoffee))
                .build());

        // ── FoodCategory + FoodItem seeds ──────────────────────────────────────
        // Burger King menu
        FoodCategory bkBurgers = saveFoodCat(burgerKing, "Burgers", 1);
        FoodCategory bkSides   = saveFoodCat(burgerKing, "Sides",   2);
        saveFoodItem(bkBurgers, burgerKing, "Cheese Burger",  "Classic cheese burger with lettuce and tomato",  8.99,  false, true);
        saveFoodItem(bkBurgers, burgerKing, "Double Whopper", "Double beef patty with all the fixings",         11.99, false, true);
        saveFoodItem(bkBurgers, burgerKing, "Crispy Chicken", "Crispy fried chicken sandwich",                  9.49,  false, false);
        saveFoodItem(bkSides,   burgerKing, "French Fries",   "Crispy golden fries",                            3.99,  true,  true);
        saveFoodItem(bkSides,   burgerKing, "Onion Rings",    "Beer-battered onion rings",                      4.49,  true,  false);

        // Sushi Master menu
        FoodCategory smRolls  = saveFoodCat(sushiMaster, "Sushi Rolls", 1);
        FoodCategory smSashimi = saveFoodCat(sushiMaster, "Sashimi",    2);
        saveFoodItem(smRolls,  sushiMaster, "California Roll",   "Crab, avocado, cucumber",        12.99, false, true);
        saveFoodItem(smRolls,  sushiMaster, "Dragon Roll",       "Shrimp tempura, avocado on top", 14.99, false, true);
        saveFoodItem(smRolls,  sushiMaster, "Spicy Tuna Roll",   "Spicy tuna, cucumber",           13.49, false, false);
        saveFoodItem(smSashimi, sushiMaster, "Salmon Sashimi",   "6 pieces of fresh salmon",       16.99, false, true);

        // Spice Route menu
        FoodCategory srMains = saveFoodCat(spiceRoute, "Main Course", 1);
        FoodCategory srBreads = saveFoodCat(spiceRoute, "Breads", 2);
        saveFoodItem(srMains,  spiceRoute, "Butter Chicken",  "Creamy tomato-based chicken curry",      13.99, false, true);
        saveFoodItem(srMains,  spiceRoute, "Dal Makhani",     "Slow-cooked black lentils in butter",    11.99, true,  true);
        saveFoodItem(srMains,  spiceRoute, "Paneer Tikka",    "Grilled cottage cheese with spices",     12.49, true,  false);
        saveFoodItem(srBreads, spiceRoute, "Garlic Naan",     "Oven-baked garlic naan",                  2.99, true,  true);

        // Pizza Napoli menu
        FoodCategory pnPizzas = saveFoodCat(pizzaNapoli, "Pizzas", 1);
        saveFoodItem(pnPizzas, pizzaNapoli, "Margherita",       "Tomato, mozzarella, basil",              11.99, true,  true);
        saveFoodItem(pnPizzas, pizzaNapoli, "Pepperoni Supreme","Loaded with pepperoni and cheese",        14.99, false, true);
        saveFoodItem(pnPizzas, pizzaNapoli, "Truffle Mushroom", "Wild mushrooms with truffle oil",         15.99, true,  false);

        // Wok & Roll menu
        FoodCategory wrNoodles = saveFoodCat(wokAndRoll, "Noodles", 1);
        FoodCategory wrDimSum  = saveFoodCat(wokAndRoll, "Dim Sum",  2);
        saveFoodItem(wrNoodles, wokAndRoll, "Hakka Noodles",  "Classic stir-fried noodles",            9.99, false, true);
        saveFoodItem(wrNoodles, wokAndRoll, "Pad Thai",       "Thai rice noodles with peanuts",         11.99, false, false);
        saveFoodItem(wrDimSum,  wokAndRoll, "Chicken Dim Sum","Steamed chicken dumplings (6 pcs)",       8.99, false, true);
        saveFoodItem(wrDimSum,  wokAndRoll, "Veg Dim Sum",    "Steamed vegetable dumplings (6 pcs)",     7.99, true,  false);

        // Green Bowl menu
        FoodCategory gbBowls = saveFoodCat(greenBowl, "Bowls", 1);
        saveFoodItem(gbBowls, greenBowl, "Avocado Power Bowl", "Avocado, quinoa, roasted veggies",     12.99, true, true);
        saveFoodItem(gbBowls, greenBowl, "Protein Warrior",    "Chicken, brown rice, greens",          13.99, false, false);

        // Taco Loco menu
        FoodCategory tlTacos = saveFoodCat(tacoLoco, "Tacos", 1);
        saveFoodItem(tlTacos, tacoLoco, "Chicken Tacos",  "Grilled chicken with salsa (3 pcs)",  9.99,  false, true);
        saveFoodItem(tlTacos, tacoLoco, "Beef Burrito",   "Loaded beef burrito with guac",       11.99, false, true);
        saveFoodItem(tlTacos, tacoLoco, "Veggie Taco",    "Black bean and corn tacos (3 pcs)",    8.99, true,  false);

        // Dessert Lab menu
        FoodCategory dlDesserts = saveFoodCat(dessertLab, "Desserts", 1);
        saveFoodItem(dlDesserts, dessertLab, "Chocolate Lava Cake", "Warm chocolate cake with molten center", 7.99, true, true);
        saveFoodItem(dlDesserts, dessertLab, "Tiramisu",            "Classic Italian dessert",                 6.99, true, true);
        saveFoodItem(dlDesserts, dessertLab, "Belgian Waffle",      "Fresh waffle with cream and fruits",      5.99, true, false);

        // Brew & Bite menu
        FoodCategory bbDrinks = saveFoodCat(brewAndBite, "Hot Drinks",  1);
        FoodCategory bbSnacks = saveFoodCat(brewAndBite, "Snacks",      2);
        saveFoodItem(bbDrinks, brewAndBite, "Cappuccino",    "Espresso with steamed milk foam",      3.99, true, true);
        saveFoodItem(bbDrinks, brewAndBite, "Cold Brew",     "Slow-steeped cold brew coffee",        4.49, true, true);
        saveFoodItem(bbSnacks, brewAndBite, "Avocado Toast", "Sourdough with avocado and poached egg",7.99, true, false);

        // Sakura Sushi menu
        FoodCategory ssRolls = saveFoodCat(sakuraSushi, "Premium Rolls", 1);
        FoodCategory ssBento = saveFoodCat(sakuraSushi, "Bento Boxes",   2);
        saveFoodItem(ssRolls, sakuraSushi, "Rainbow Roll",     "Assorted fish over California roll",  16.99, false, true);
        saveFoodItem(ssRolls, sakuraSushi, "Tiger Roll",       "Prawn tempura with avocado",          15.49, false, true);
        saveFoodItem(ssRolls, sakuraSushi, "Veggie Roll",      "Avocado, cucumber, pickle",            9.99, true,  false);
        saveFoodItem(ssBento, sakuraSushi, "Salmon Bento",     "Grilled salmon with rice and miso",  18.99, false, true);

        // Royal Biryani House menu
        FoodCategory rbBiryani = saveFoodCat(royalBiryani, "Biryani", 1);
        FoodCategory rbSides   = saveFoodCat(royalBiryani, "Sides",   2);
        saveFoodItem(rbBiryani, royalBiryani, "Chicken Dum Biryani",   "Slow-cooked Hyderabadi chicken biryani",  14.99, false, true);
        saveFoodItem(rbBiryani, royalBiryani, "Mutton Biryani",        "Tender mutton with aromatic rice",        17.99, false, true);
        saveFoodItem(rbBiryani, royalBiryani, "Veg Biryani",           "Mixed vegetables with basmati rice",      11.99, true,  false);
        saveFoodItem(rbSides,   royalBiryani, "Raita",                 "Yogurt with cucumber and mint",            2.99, true,  false);

        // The Smash House menu
        FoodCategory shBurgers = saveFoodCat(smashHouse, "Smash Burgers", 1);
        FoodCategory shShakes  = saveFoodCat(smashHouse, "Shakes",        2);
        saveFoodItem(shBurgers, smashHouse, "Classic Smash",      "Double smash patty with American cheese",    11.99, false, true);
        saveFoodItem(shBurgers, smashHouse, "BBQ Bacon Smash",    "Smash patty with bacon and BBQ sauce",       13.99, false, true);
        saveFoodItem(shBurgers, smashHouse, "Mushroom Swiss",     "Smash patty with sautéed mushrooms",         12.49, false, false);
        saveFoodItem(shShakes,  smashHouse, "Chocolate Milkshake","Thick chocolate shake",                        5.99, true, false);

        // Fired Up Pizza menu
        FoodCategory fpPizzas = saveFoodCat(firedUpPizza, "Gourmet Pizzas", 1);
        saveFoodItem(fpPizzas, firedUpPizza, "Four Cheese",       "Mozzarella, parmesan, gorgonzola, cheddar", 14.99, true,  true);
        saveFoodItem(fpPizzas, firedUpPizza, "BBQ Chicken",       "Grilled chicken with BBQ sauce",             13.99, false, true);
        saveFoodItem(fpPizzas, firedUpPizza, "Truffle Mushroom",  "Wild mushrooms with truffle oil",            16.99, true,  false);
        saveFoodItem(fpPizzas, firedUpPizza, "Veggie Supreme",    "Seasonal vegetables on tomato base",          12.99, true, false);

        // Dragon Palace menu
        FoodCategory dpMains = saveFoodCat(dragonPalace, "Main Dishes", 1);
        FoodCategory dpDims  = saveFoodCat(dragonPalace, "Dim Sum",     2);
        saveFoodItem(dpMains, dragonPalace, "Peking Duck",         "Classic crispy Peking duck with pancakes",  22.99, false, true);
        saveFoodItem(dpMains, dragonPalace, "Sweet & Sour Chicken","Battered chicken in tangy sauce",            12.99, false, true);
        saveFoodItem(dpMains, dragonPalace, "Kung Pao Tofu",       "Tofu with peanuts and chili sauce",          10.99, true,  false);
        saveFoodItem(dpDims,  dragonPalace, "Pork Dumplings",      "Pan-fried pork dumplings (8 pcs)",           9.99, false, true);

        // ── Coupons ─────────────────────────────────────────────────────────────
        Instant now = Instant.now();
        Instant oneYearLater = now.plus(365, ChronoUnit.DAYS);
        Instant yesterday = now.minus(1, ChronoUnit.DAYS);

        if (couponRepository.findByCode("CRAVE20").isEmpty()) {
            couponRepository.save(Coupon.builder()
                    .code("CRAVE20")
                    .description("20% off on orders above ₹300")
                    .discountType(DiscountType.PERCENTAGE)
                    .discountValue(BigDecimal.valueOf(20))
                    .maximumDiscount(BigDecimal.valueOf(100))
                    .minimumOrderAmount(BigDecimal.valueOf(300))
                    .validFrom(yesterday)
                    .validUntil(oneYearLater)
                    .usageLimit(1000)
                    .usedCount(0)
                    .isActive(true)
                    .build());
        }

        if (couponRepository.findByCode("WELCOME150").isEmpty()) {
            couponRepository.save(Coupon.builder()
                    .code("WELCOME150")
                    .description("Flat ₹150 off on orders above ₹499")
                    .discountType(DiscountType.FIXED)
                    .discountValue(BigDecimal.valueOf(150))
                    .maximumDiscount(BigDecimal.valueOf(150))
                    .minimumOrderAmount(BigDecimal.valueOf(499))
                    .validFrom(yesterday)
                    .validUntil(oneYearLater)
                    .usageLimit(500)
                    .usedCount(0)
                    .isActive(true)
                    .build());
        }

        if (couponRepository.findByCode("FIRSTORDER").isEmpty()) {
            couponRepository.save(Coupon.builder()
                    .code("FIRSTORDER")
                    .description("30% off up to ₹150 on your first order")
                    .discountType(DiscountType.PERCENTAGE)
                    .discountValue(BigDecimal.valueOf(30))
                    .maximumDiscount(BigDecimal.valueOf(150))
                    .minimumOrderAmount(BigDecimal.valueOf(200))
                    .validFrom(yesterday)
                    .validUntil(oneYearLater)
                    .usageLimit(1000)
                    .usedCount(0)
                    .isActive(true)
                    .build());
        }

        log.info("Database successfully seeded with {} restaurants and coupons!", restaurantRepository.count());
    }

    private RestaurantCategory saveCategory(String name, String description) {
        return restaurantCategoryRepository.findByName(name).orElseGet(() ->
                restaurantCategoryRepository.save(RestaurantCategory.builder()
                        .name(name)
                        .description(description)
                        .build()));
    }

    private FoodCategory saveFoodCat(Restaurant restaurant, String name, int order) {
        FoodCategory cat = FoodCategory.builder()
                .restaurant(restaurant)
                .name(name)
                .description(name + " items")
                .displayOrder(order)
                .build();
        return foodCategoryRepository.save(cat);
    }

    private void saveFoodItem(FoodCategory category, Restaurant restaurant,
                               String name, String description, double price,
                               boolean isVegetarian, boolean isBestseller) {
        foodItemRepository.save(FoodItem.builder()
                .category(category)
                .restaurant(restaurant)
                .name(name)
                .description(description)
                .price(BigDecimal.valueOf(price))
                .isVegetarian(isVegetarian)
                .isBestseller(isBestseller)
                .isAvailable(true)
                .build());
    }
}
