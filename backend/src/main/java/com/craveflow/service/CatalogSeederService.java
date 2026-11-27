package com.craveflow.service;

import com.craveflow.dto.CatalogSeedResultDto;
import com.craveflow.entity.*;
import com.craveflow.enums.DiscountType;
import com.craveflow.enums.Role;
import com.craveflow.enums.VehicleType;
import com.craveflow.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogSeederService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantCategoryRepository restaurantCategoryRepository;
    private final FoodCategoryRepository foodCategoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final AddressRepository addressRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    public record DemoItem(String name, String description, double price, boolean veg, boolean bestseller, String category) {}

    public record DemoRestaurant(
            String name,
            String description,
            String categoryName,
            String categoryDesc,
            String address,
            String serviceableLocalities,
            double lat,
            double lng,
            double rating,
            int reviews,
            int minTime,
            int maxTime,
            double deliveryFee,
            String priceRange,
            boolean hasOffer,
            String offerText,
            String coverImage,
            List<DemoItem> items
    ) {}

    private Set<String> getAssociatedCategoryNames(String restaurantName, String primaryCategory) {
        Set<String> set = new LinkedHashSet<>();
        set.add(primaryCategory);
        if (restaurantName.contains("Pizza Hearth")) {
            set.addAll(List.of("Burgers", "Pizza", "Fast Food", "Burgers and American Fast Food", "Café and Sandwiches"));
        } else if (restaurantName.contains("Golden Wok")) {
            set.addAll(List.of("Asian", "Chinese", "Asian and Sushi", "Sushi", "Momos and Tibetan"));
        } else if (restaurantName.contains("Royal Sweet")) {
            set.addAll(List.of("Desserts", "Desserts and Ice Cream", "Bakery"));
        } else if (restaurantName.contains("Dosa Junction")) {
            set.addAll(List.of("Coffee", "South Indian", "Café and Sandwiches", "Healthy Food and Beverages"));
        } else if (restaurantName.contains("Pind Di Rasoi")) {
            set.addAll(List.of("Healthy", "Healthy Food and Beverages", "Dhaba and Thali", "Pure Vegetarian Thali"));
        } else if (restaurantName.contains("Chowk Chaat")) {
            set.addAll(List.of("Mexican", "Street Food and Chaat", "Chaat & Snacks"));
        } else if (restaurantName.contains("Markanda Highway")) {
            set.addAll(List.of("North Indian and Mughlai", "Punjabi and Tandoori", "Dhaba and Thali"));
        } else if (restaurantName.contains("Chole Bhature")) {
            set.addAll(List.of("Street Food and Chaat", "Breakfast", "Punjabi and Tandoori"));
        }
        return set;
    }

    @Transactional
    public CatalogSeedResultDto seedCatalog() {
        log.info("Starting safe idempotent catalog seeding for Shahbad Markanda (PIN 136135)...");

        // 0. Clean any contaminated customer addresses
        cleanContaminatedAddresses();

        // 1. Ensure Demo Users
        String defaultHashedPassword = passwordEncoder.encode("password123");

        User owner = userRepository.findByEmail("owner@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Restaurant Owner")
                        .email("owner@example.com")
                        .passwordHash(defaultHashedPassword)
                        .phone("+919876543210")
                        .role(Role.RESTAURANT_OWNER)
                        .build()));

        User testCustomer = userRepository.findByEmail("testuser@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Test User")
                        .email("testuser@example.com")
                        .passwordHash(defaultHashedPassword)
                        .phone("+919876543211")
                        .role(Role.CUSTOMER)
                        .build()));

        if (addressRepository.findByUserId(testCustomer.getId()).isEmpty()) {
            addressRepository.save(Address.builder()
                    .user(testCustomer)
                    .label("Home")
                    .addressLine1("House No. 125, Model Town")
                    .addressLine2("Near Gurudwara Sahib")
                    .city("Shahbad Markanda")
                    .state("Haryana")
                    .postalCode("136135")
                    .latitude(30.1708)
                    .longitude(76.8711)
                    .isDefault(true)
                    .build());
        }

        User deliveryUser = userRepository.findByEmail("delivery@example.com")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Rider Dave")
                        .email("delivery@example.com")
                        .passwordHash(defaultHashedPassword)
                        .phone("+919876543212")
                        .role(Role.DELIVERY_PARTNER)
                        .build()));

        if (deliveryPartnerRepository.findByUserId(deliveryUser.getId()).isEmpty()) {
            deliveryPartnerRepository.save(DeliveryPartner.builder()
                    .user(deliveryUser)
                    .vehicleType(VehicleType.BIKE)
                    .vehicleNumber("HR-07-AB-1234")
                    .isOnline(true)
                    .isAvailable(true)
                    .currentLatitude(30.1708)
                    .currentLongitude(76.8711)
                    .rating(BigDecimal.valueOf(4.9))
                    .totalDeliveries(128)
                    .build());
        }

        if (userRepository.findByEmail("admin@example.com").isEmpty()) {
            userRepository.save(User.builder()
                    .name("Admin User")
                    .email("admin@example.com")
                    .passwordHash(defaultHashedPassword)
                    .phone("+919876543213")
                    .role(Role.ADMIN)
                    .build());
        }

        // 2. Ensure Standard Coupons
        seedCoupons();

        // 3. Build Full Catalog of 8 Shahbad Markanda Demo Restaurants
        List<DemoRestaurant> demoCatalog = buildCatalog();

        int restaurantsInserted = 0;
        int restaurantsExisting = 0;
        int itemsInserted = 0;
        int itemsExisting = 0;

        for (DemoRestaurant demo : demoCatalog) {
            Set<RestaurantCategory> resolvedCategories = new HashSet<>();
            for (String catName : getAssociatedCategoryNames(demo.name(), demo.categoryName())) {
                RestaurantCategory rc = restaurantCategoryRepository.findByName(catName)
                        .orElseGet(() -> restaurantCategoryRepository.save(RestaurantCategory.builder()
                                .name(catName)
                                .description(catName + " cuisine in Shahbad Markanda")
                                .build()));
                resolvedCategories.add(rc);
            }

            Optional<Restaurant> existingOpt = restaurantRepository.findByName(demo.name());
            Restaurant restaurant;
            if (existingOpt.isEmpty()) {
                restaurant = Restaurant.builder()
                        .name(demo.name())
                        .description(demo.description())
                        .address(demo.address())
                        .serviceableLocalities(demo.serviceableLocalities())
                        .latitude(demo.lat())
                        .longitude(demo.lng())
                        .owner(owner)
                        .rating(BigDecimal.valueOf(demo.rating()))
                        .reviewCount(demo.reviews())
                        .estimatedDeliveryMin(demo.minTime())
                        .estimatedDeliveryMax(demo.maxTime())
                        .deliveryFee(BigDecimal.valueOf(demo.deliveryFee()))
                        .priceRange(demo.priceRange())
                        .hasOffer(demo.hasOffer())
                        .offerText(demo.offerText())
                        .coverImage(demo.coverImage())
                        .isOpen(true)
                        .isActive(true)
                        .categories(new HashSet<>(resolvedCategories))
                        .build();
                restaurant = restaurantRepository.save(restaurant);
                restaurantsInserted++;
            } else {
                restaurant = existingOpt.get();
                restaurant.setAddress(demo.address());
                restaurant.setServiceableLocalities(demo.serviceableLocalities());
                restaurant.setDescription(demo.description());
                if (restaurant.getCategories() == null) {
                    restaurant.setCategories(new HashSet<>(resolvedCategories));
                } else {
                    restaurant.getCategories().addAll(resolvedCategories);
                }
                restaurant = restaurantRepository.save(restaurant);
                restaurantsExisting++;
            }

            final Restaurant targetRestaurant = restaurant;

            // Group items into food categories
            Map<String, FoodCategory> foodCatCache = new HashMap<>();
            for (DemoItem item : demo.items()) {
                FoodCategory foodCat = foodCatCache.computeIfAbsent(item.category(), catName ->
                        foodCategoryRepository.findByRestaurantIdAndName(targetRestaurant.getId(), catName)
                                .orElseGet(() -> foodCategoryRepository.save(FoodCategory.builder()
                                        .restaurant(targetRestaurant)
                                        .name(catName)
                                        .description(catName + " specials")
                                        .displayOrder(0)
                                        .build()))
                );

                Optional<FoodItem> existingItem = foodItemRepository.findByRestaurantIdAndName(targetRestaurant.getId(), item.name());
                if (existingItem.isEmpty()) {
                    foodItemRepository.save(FoodItem.builder()
                            .restaurant(targetRestaurant)
                            .category(foodCat)
                            .name(item.name())
                            .description(item.description())
                            .price(BigDecimal.valueOf(item.price()))
                            .isVegetarian(item.veg())
                            .isBestseller(item.bestseller())
                            .rating(BigDecimal.valueOf(4.5))
                            .isAvailable(true)
                            .image(demo.coverImage())
                            .build());
                    itemsInserted++;
                } else {
                    itemsExisting++;
                }
            }
        }

        String summary = String.format(
                "Shahbad Markanda catalog seeding complete. Restaurants: %d inserted, %d existing. Menu Items: %d inserted, %d existing.",
                restaurantsInserted, restaurantsExisting, itemsInserted, itemsExisting
        );
        log.info(summary);

        return new CatalogSeedResultDto(restaurantsInserted, restaurantsExisting, itemsInserted, itemsExisting, summary);
    }

    private void seedCoupons() {
        saveCouponIfNotExists("CRAVE20", "20% off on all orders above ₹300 (Max ₹100)",
                DiscountType.PERCENTAGE, 20.0, 100.0, 300.0, 500);
        saveCouponIfNotExists("WELCOME150", "Flat ₹150 off on orders above ₹499",
                DiscountType.FIXED, 150.0, 150.0, 499.0, 1000);
        saveCouponIfNotExists("FIRSTORDER", "30% off on your first order above ₹200 (Max ₹150)",
                DiscountType.PERCENTAGE, 30.0, 150.0, 200.0, 2000);
        saveCouponIfNotExists("FREEDEL", "Free delivery on orders above ₹249",
                DiscountType.FIXED, 35.0, 35.0, 249.0, 5000);
        saveCouponIfNotExists("CRAVE50", "Flat ₹50 off on quick bites above ₹199",
                DiscountType.FIXED, 50.0, 50.0, 199.0, 1500);
    }

    private void saveCouponIfNotExists(String code, String description, DiscountType type,
                                       double value, double maxDiscount, double minOrder, int limit) {
        if (!couponRepository.existsByCode(code)) {
            couponRepository.save(Coupon.builder()
                    .code(code)
                    .description(description)
                    .discountType(type)
                    .discountValue(BigDecimal.valueOf(value))
                    .maximumDiscount(BigDecimal.valueOf(maxDiscount))
                    .minimumOrderAmount(BigDecimal.valueOf(minOrder))
                    .usageLimit(limit)
                    .usedCount(0)
                    .validFrom(Instant.now().minus(1, ChronoUnit.DAYS))
                    .validUntil(Instant.now().plus(365, ChronoUnit.DAYS))
                    .isActive(true)
                    .build());
        }
    }

    private List<DemoRestaurant> buildCatalog() {
        List<DemoRestaurant> list = new ArrayList<>();

        // 1. Markanda Highway Dhaba (Demo)
        list.add(new DemoRestaurant(
                "Markanda Highway Dhaba (Demo)",
                "Authentic Punjabi dhaba experience on GT Road Shahbad Markanda with slow-simmered dal makhani, soft butter naans, and rich gravies.",
                "North Indian & Punjabi",
                "Authentic tandoori breads, rich butter curries, and dhaba specials",
                "Near Markanda Bridge, GT Road, Shahbad Markanda, Haryana 136135",
                "GT Road, Model Town, Sadar Bazar, Ladwa Road, Barara Road, Mohan Nagar, Subhash Nagar, Peace Colony, All Shahbad Markanda",
                30.1708, 76.8711, 4.7, 850, 20, 35, 30.0, "₹₹",
                true, "20% OFF up to ₹100 | Code CRAVE20",
                "https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Dal Makhani Special", "Slow cooked black lentils with churned butter and fresh cream", 249.0, true, true, "Mains"),
                        new DemoItem("Paneer Butter Masala", "Cubes of cottage cheese in rich tomato and cashew gravy", 269.0, true, true, "Mains"),
                        new DemoItem("Kadhai Paneer", "Paneer tossed with bell peppers and roasted coriander seeds", 279.0, true, false, "Mains"),
                        new DemoItem("Shahi Paneer", "Fresh paneer in royal aromatic white gravy with dry fruits", 289.0, true, false, "Mains"),
                        new DemoItem("Butter Naan", "Clay oven baked naan brushed with melting butter", 59.0, true, true, "Breads"),
                        new DemoItem("Garlic Naan", "Tandoori bread with crushed garlic and fresh cilantro", 69.0, true, false, "Breads"),
                        new DemoItem("Tandoori Roti", "Crisp whole wheat bread baked in clay tandoor", 25.0, true, false, "Breads"),
                        new DemoItem("Amritsari Kulcha with Chole", "Stuffed potato kulcha served with spicy pindi chole", 189.0, true, true, "Combos"),
                        new DemoItem("Jeera Rice", "Fragrant basmati rice tempered with roasted cumin seeds", 129.0, true, false, "Rice"),
                        new DemoItem("Sweet Lassi", "Thick chilled Punjabi sweet lassi topped with malai", 69.0, true, false, "Beverages"),
                        new DemoItem("Gulab Jamun (2 pcs)", "Warm khoya dumplings dipped in saffron sugar syrup", 79.0, true, true, "Desserts")
                )
        ));

        // 2. Sardar Ji De Chole Bhature (Demo)
        list.add(new DemoRestaurant(
                "Sardar Ji De Chole Bhature (Demo)",
                "Shahbad Markanda's celebrated morning and afternoon favorite: golden puffed bhature with spicy Punjabi pindi chole and tangy amla pickle.",
                "Street Food & Breakfast",
                "Famous crispy bhature, pindi chole, samosas, and breakfast delights",
                "Main Market, Sadar Bazar, Shahbad Markanda, Haryana 136135",
                "Sadar Bazar, Model Town, Subhash Nagar, Mohan Nagar, Peace Colony, All Shahbad Markanda",
                30.1715, 76.8720, 4.8, 1120, 15, 25, 25.0, "₹",
                true, "Free Lassi on orders above ₹299",
                "https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Special Paneer Chole Bhature", "Two golden bhature stuffed with paneer, spicy chole, pickle and onion salad", 120.0, true, true, "Specials"),
                        new DemoItem("Classic Chole Bhature", "Two fluffy bhature served with traditional pindi chole", 100.0, true, true, "Specials"),
                        new DemoItem("Aloo Puri Thali (4 Puris)", "Crisp wheat puris with tangy spiced potato gravy and methi chutney", 99.0, true, true, "Breakfast"),
                        new DemoItem("Bedmi Puri with Aloo Sabzi", "Urad dal stuffed puris served with spicy hing aloo", 110.0, true, false, "Breakfast"),
                        new DemoItem("Samosa Chaat (2 pcs)", "Crushed hot samosas topped with chole, sweet curd and imli chutney", 60.0, true, false, "Chaat"),
                        new DemoItem("Lassi Malai Maar Ke", "Traditional sweet churning lassi served in an earthen kulhad", 60.0, true, true, "Beverages"),
                        new DemoItem("Boondi Raita", "Salted curd with crispy fried gram flour droplets", 45.0, true, false, "Sides"),
                        new DemoItem("Hot Gulab Jamun (2 pcs)", "Freshly fried syrupy khoya sweets", 60.0, true, false, "Desserts")
                )
        ));

        // 3. Royal Sweet Palace (Demo)
        list.add(new DemoRestaurant(
                "Royal Sweet Palace (Demo)",
                "Handcrafted pure desi ghee sweets, fresh milk rabri, hot jalebis, and evening snacks on Ladwa Road.",
                "Mithai & Desserts",
                "Pure desi ghee sweets, fresh milk rabri, hot jalebis, and festive savories",
                "Shop 14, Ladwa Road, Shahbad Markanda, Haryana 136135",
                "Ladwa Road, Model Town, HUDA Sector 1, Sadar Bazar, All Shahbad Markanda",
                30.1702, 76.8745, 4.6, 640, 15, 30, 20.0, "₹₹",
                true, "Flat ₹50 OFF on sweets above ₹349 | Code CRAVE50",
                "https://images.unsplash.com/photo-1599488615731-7e5c2823ff28?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Hot Jalebi with Rabri (250g)", "Crisp golden jalebis immersed in syrup served with thick rabri", 99.0, true, true, "Hot Sweets"),
                        new DemoItem("Rasmalai (2 pcs)", "Soft cottage cheese patties in saffron flavored chilled milk", 90.0, true, true, "Chilled Sweets"),
                        new DemoItem("Kaju Katli (250g)", "Diamond cut cashew nut fudge made with pure ingredients", 260.0, true, true, "Dry Fruit Sweets"),
                        new DemoItem("Motichoor Ladoo (250g)", "Melt-in-mouth gram flour pearls cooked in pure desi ghee", 160.0, true, false, "Ghee Sweets"),
                        new DemoItem("Milk Cake (250g)", "Traditional caramelized granulated milk fudge", 180.0, true, false, "Milk Sweets"),
                        new DemoItem("Rasgulla (2 pcs)", "Spongy cottage cheese balls soaked in light sugar syrup", 60.0, true, false, "Syrup Sweets"),
                        new DemoItem("Dhokla Plate (200g)", "Steamed spongy savory gram flour snack with mustard tempering", 65.0, true, true, "Snacks"),
                        new DemoItem("Khandvi (200g)", "Rolled gram flour sheets tempered with mustard and fresh coconut", 75.0, true, false, "Snacks")
                )
        ));

        // 4. The Pizza Hearth (Demo)
        list.add(new DemoRestaurant(
                "The Pizza Hearth (Demo)",
                "Crispy hand-stretched pizzas, cheesy garlic breads, and loaded shakes in Model Town Shahbad.",
                "Pizza & Fast Food",
                "Wood-fired crust pizzas, garlic breads, burgers, and decadent shakes",
                "Opposite Community Center, Model Town, Shahbad Markanda, Haryana 136135",
                "Model Town, HUDA Sector 1, Peace Colony, Subhash Nagar, Sadar Bazar, All Shahbad Markanda",
                30.1690, 76.8685, 4.5, 920, 20, 35, 30.0, "₹₹",
                true, "Buy 1 Get 1 on Medium Pizzas",
                "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Farmhouse Supreme Pizza", "Mozzarella, capsicum, onion, tomato, and fresh mushrooms", 299.0, true, true, "Pizzas"),
                        new DemoItem("Paneer Makhani Pizza", "Spiced cottage cheese tikka with rich makhani sauce and onions", 329.0, true, true, "Pizzas"),
                        new DemoItem("Margherita Classic Pizza", "Double cheese with herb infused Italian tomato sauce", 199.0, true, false, "Pizzas"),
                        new DemoItem("Cheesy Garlic Bread", "Freshly baked baguette topped with garlic butter and melted cheese", 129.0, true, true, "Sides"),
                        new DemoItem("Peri Peri French Fries", "Crispy potato fries tossed in spicy peri peri seasoning", 99.0, true, false, "Sides"),
                        new DemoItem("Veggie Burger Deluxe", "Crisp veggie patty with iceberg lettuce and secret sauce", 119.0, true, false, "Burgers"),
                        new DemoItem("Choco Lava Cake", "Warm chocolate sponge cake with gooey melted chocolate center", 99.0, true, true, "Desserts"),
                        new DemoItem("Cold Coffee with Ice Cream", "Blended rich espresso with chilled milk and vanilla scoop", 119.0, true, false, "Beverages")
                )
        ));

        // 5. Chowk Chaat Corner (Demo)
        list.add(new DemoRestaurant(
                "Chowk Chaat Corner (Demo)",
                "Shahbad's favorite street chaat stall serving crisp golgappe, dahi bhalla, and hot tikkis.",
                "Chaat & Snacks",
                "Shahbad's favorite golgappe, dahi bhalla, tikki chaat, and pav bhaji",
                "Near Aggarwal Dharamshala, Subhash Nagar, Shahbad Markanda, Haryana 136135",
                "Subhash Nagar, Sadar Bazar, Mohan Nagar, Model Town, All Shahbad Markanda",
                30.1720, 76.8700, 4.6, 540, 15, 25, 20.0, "₹",
                false, "",
                "https://images.unsplash.com/photo-1601050690597-df0568f70950?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Golgappe (Pani Puri - 6 pcs)", "Crisp semolina puris with spicy mint and sweet tamarind water", 40.0, true, true, "Chaat"),
                        new DemoItem("Dahi Bhalla Papdi Chaat", "Soft lentil dumplings in sweet yogurt with crunchy papdi and spices", 80.0, true, true, "Chaat"),
                        new DemoItem("Crispy Aloo Tikki with Chole", "Shallow fried potato patties smothered in spiced chole and chutneys", 70.0, true, true, "Chaat"),
                        new DemoItem("Butter Pav Bhaji", "Spicy mashed vegetable gravy served with two butter toasted pavs", 110.0, true, true, "Mains"),
                        new DemoItem("Raj Kachori Royal", "Large crisp kachori filled with sprouts, potato, yogurt and sev", 95.0, true, false, "Specials"),
                        new DemoItem("Sev Puri", "Crisp flat puris topped with potato mash, chutneys and fine sev", 60.0, true, false, "Chaat"),
                        new DemoItem("Masala Corn Chaat", "Steamed sweet corn tossed in butter, lemon juice and chaat masala", 60.0, true, false, "Snacks")
                )
        ));

        // 6. Golden Wok Chinese (Demo)
        list.add(new DemoRestaurant(
                "Golden Wok Chinese (Demo)",
                "Indo-Chinese street wok: crispy chilli paneer, steaming momos, and wok tossed hakka noodles.",
                "Chinese & Asian",
                "Sizzling wok noodles, Manchurian, fried rice, and Indo-Chinese starters",
                "Barara Road Chowk, Shahbad Markanda, Haryana 136135",
                "Barara Road, Model Town, Railway Station Road, GT Road, All Shahbad Markanda",
                30.1735, 76.8740, 4.4, 480, 20, 30, 25.0, "₹₹",
                true, "15% OFF on Asian Combos",
                "https://images.unsplash.com/photo-1541696432-82c6da8ce7bf?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Veg Hakka Noodles", "Wok-tossed noodles with shredded cabbage, bell peppers and scallions", 149.0, true, true, "Noodles"),
                        new DemoItem("Chilli Paneer Gravy", "Crisp paneer cubes tossed in spicy soy-garlic sauce with capsicum", 199.0, true, true, "Mains"),
                        new DemoItem("Veg Manchurian Gravy", "Minced vegetable balls simmered in savory Chinese Manchurian sauce", 169.0, true, true, "Mains"),
                        new DemoItem("Schezwan Fried Rice", "Long grain rice wok tossed in spicy red Schezwan chili paste", 159.0, true, false, "Rice"),
                        new DemoItem("Crispy Veg Spring Rolls (6 pcs)", "Deep fried crunchy rolls filled with glass noodles and vegetables", 119.0, true, false, "Starters"),
                        new DemoItem("Honey Chilli Potato", "Crisp potato fingers glazed in sweet and spicy chili honey sauce", 139.0, true, true, "Starters"),
                        new DemoItem("Steamed Veg Momos (6 pcs)", "Tibetan style dumplings stuffed with minced vegetables, served with red chutney", 99.0, true, false, "Momos"),
                        new DemoItem("Kurkure Fried Momos (6 pcs)", "Crispy cornflake coated deep fried vegetable dumplings", 129.0, true, false, "Momos")
                )
        ));

        // 7. Pind Di Rasoi (Demo)
        list.add(new DemoRestaurant(
                "Pind Di Rasoi (Demo)",
                "Wholesome home-style vegetarian thalis, sarson ka saag with makki roti, and dal tadka in Mohan Nagar.",
                "Pure Vegetarian Thali",
                "Homestyle nutritious meals, traditional Punjabi thalis, and fresh tawa rotis",
                "Mohan Nagar Main Street, Shahbad Markanda, Haryana 136135",
                "Mohan Nagar, Sadar Bazar, Model Town, HUDA Sector 1, All Shahbad Markanda",
                30.1680, 76.8715, 4.7, 760, 20, 35, 25.0, "₹₹",
                true, "Free Gulab Jamun with Special Thali",
                "https://images.unsplash.com/photo-1546833999-b9f581a1996d?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Special Punjabi Thali", "Paneer dish, Dal Makhani, Seasonal Sabzi, Raita, Jeera Rice, 2 Naan or 4 Roti, Sweet", 219.0, true, true, "Thalis"),
                        new DemoItem("Shahi Paneer Thali", "Shahi Paneer, Yellow Dal Tadka, Rice, 3 Tawa Roti with ghee, Salad, Achar", 199.0, true, true, "Thalis"),
                        new DemoItem("Sarson Ka Saag & Makki Roti (Seasonal)", "Slow cooked mustard greens served with 2 makki rotis, white butter and jaggery", 189.0, true, true, "Specials"),
                        new DemoItem("Yellow Dal Tadka with Steamed Rice", "Comforting yellow lentil tempered with cumin, garlic and ghee", 149.0, true, false, "Combos"),
                        new DemoItem("Tawa Roti with Desi Ghee (4 pcs)", "Homestyle whole wheat flatbreads brushed with pure ghee", 40.0, true, false, "Breads"),
                        new DemoItem("Mixed Seasonal Vegetable", "Farm fresh vegetables cooked in light cumin and tomato gravy", 139.0, true, false, "Mains"),
                        new DemoItem("Boondi Raita", "Churned yogurt with salted boondi and roasted cumin", 49.0, true, false, "Sides"),
                        new DemoItem("Kheer", "Slow-cooked fragrant rice and milk pudding with cardamom and nuts", 69.0, true, false, "Desserts")
                )
        ));

        // 8. Dosa Junction (Demo)
        list.add(new DemoRestaurant(
                "Dosa Junction (Demo)",
                "Crispy golden dosas, fluffy steamed idlis, medu vadas, and authentic South Indian filter coffee near the Railway Station.",
                "South Indian",
                "Crispy ghee roast dosas, fluffy idlis, vada sambar, and authentic filter coffee",
                "Station Road, Near Railway Crossing, Shahbad Markanda, Haryana 136135",
                "Railway Station Road, Barara Road, GT Road, Model Town, All Shahbad Markanda",
                30.1740, 76.8760, 4.5, 510, 15, 30, 25.0, "₹",
                false, "",
                "https://images.unsplash.com/photo-1589301760014-d929f3979dbc?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Masala Dosa Classic", "Crispy rice crepe filled with tempered spiced potato mash, sambar and chutneys", 119.0, true, true, "Dosas"),
                        new DemoItem("Mysore Butter Masala Dosa", "Spicy red garlic chutney spread inside crispy dosa with potato masala and butter", 149.0, true, true, "Dosas"),
                        new DemoItem("Onion Rava Dosa", "Lacy semolina crepe studded with chopped onions, green chilies and coriander", 139.0, true, false, "Dosas"),
                        new DemoItem("Paneer Dosa", "Crispy dosa filled with grated cottage cheese and mild spices", 159.0, true, false, "Dosas"),
                        new DemoItem("Steamed Idli Sambar (2 pcs)", "Soft steamed rice cakes served with steaming lentil sambar and coconut chutney", 69.0, true, true, "Tiffin"),
                        new DemoItem("Crispy Medu Vada (2 pcs)", "Crispy golden fried lentil donuts served with sambar and coconut chutney", 79.0, true, true, "Tiffin"),
                        new DemoItem("Vegetable Upma", "Roasted semolina cooked with mustard seeds, curry leaves and fresh vegetables", 65.0, true, false, "Tiffin"),
                        new DemoItem("South Indian Filter Coffee", "Traditional chicory blend brewed with frothy hot milk in a dabarah", 45.0, true, true, "Beverages")
                )
        ));

        return list;
    }

    private void cleanContaminatedAddresses() {
        try {
            List<Address> allAddresses = addressRepository.findAll();
            for (Address addr : allAddresses) {
                boolean changed = false;
                if (addr.getCity() != null && (addr.getCity().toLowerCase().contains("bangalore") || addr.getCity().toLowerCase().contains("bengaluru") || addr.getCity().toLowerCase().contains("ambala"))) {
                    addr.setCity("Shahbad Markanda");
                    addr.setState("Haryana");
                    addr.setPostalCode("136135");
                    changed = true;
                }
                if (addr.getAddressLine1() != null && (addr.getAddressLine1().toLowerCase().contains("bangalore") || addr.getAddressLine1().toLowerCase().contains("bengaluru"))) {
                    String cleanedLine1 = addr.getAddressLine1().replaceAll("(?i)\\s*,?\\s*bengaluru", "").replaceAll("(?i)\\s*,?\\s*bangalore", "").trim();
                    addr.setAddressLine1(cleanedLine1);
                    changed = true;
                }
                if (addr.getAddressLine2() != null && (addr.getAddressLine2().toLowerCase().contains("bangalore") || addr.getAddressLine2().toLowerCase().contains("bengaluru"))) {
                    String cleanedLine2 = addr.getAddressLine2().replaceAll("(?i)\\s*,?\\s*bengaluru", "").replaceAll("(?i)\\s*,?\\s*bangalore", "").trim();
                    addr.setAddressLine2(cleanedLine2.isBlank() ? null : cleanedLine2);
                    changed = true;
                }
                if (changed) {
                    addr.setLatitude(30.1708);
                    addr.setLongitude(76.8711);
                    addressRepository.save(addr);
                    log.info("Sanitized contaminated address ID: {}", addr.getId());
                }
            }
        } catch (Exception e) {
            log.warn("Address sanitization skipped or failed: {}", e.getMessage());
        }
    }
}
