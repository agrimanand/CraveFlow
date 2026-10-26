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

    @Transactional
    public CatalogSeedResultDto seedCatalog() {
        log.info("Starting safe idempotent catalog seeding...");

        // 1. Ensure Demo Users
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

        if (userRepository.findByEmail("admin@example.com").isEmpty()) {
            userRepository.save(User.builder()
                    .name("Admin User")
                    .email("admin@example.com")
                    .passwordHash(defaultHashedPassword)
                    .phone("+1987654321")
                    .role(Role.ADMIN)
                    .build());
        }

        // 2. Ensure Standard Coupons
        seedCoupons();

        // 3. Build Full Catalog of 18 Demo Restaurants
        List<DemoRestaurant> demoCatalog = buildCatalog();

        int restaurantsInserted = 0;
        int restaurantsExisting = 0;
        int itemsInserted = 0;
        int itemsExisting = 0;

        for (DemoRestaurant demo : demoCatalog) {
            RestaurantCategory cuisineCategory = restaurantCategoryRepository.findByName(demo.categoryName())
                    .orElseGet(() -> restaurantCategoryRepository.save(RestaurantCategory.builder()
                            .name(demo.categoryName())
                            .description(demo.categoryDesc())
                            .build()));

            Optional<Restaurant> existingOpt = restaurantRepository.findByName(demo.name());
            Restaurant restaurant;
            if (existingOpt.isEmpty()) {
                restaurant = Restaurant.builder()
                        .name(demo.name())
                        .description(demo.description())
                        .address(demo.address())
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
                        .categories(new HashSet<>(Set.of(cuisineCategory)))
                        .build();
                restaurant = restaurantRepository.save(restaurant);
                restaurantsInserted++;
            } else {
                restaurant = existingOpt.get();
                restaurantsExisting++;
            }

            final Restaurant targetRestaurant = restaurant;

            // Group items into food categories
            Map<String, FoodCategory> foodCatCache = new HashMap<>();
            int displayOrder = 1;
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
                "Catalog seeding complete. Restaurants: %d inserted, %d existing. Menu Items: %d inserted, %d existing.",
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

        // 1. North Indian and Mughlai
        list.add(new DemoRestaurant(
                "The Mughal Court",
                "Royal Mughlai cuisine with slow-cooked gravies, aromatic biryanis, and tandoori delicacies.",
                "North Indian and Mughlai",
                "Rich and aromatic royal Indian curries, kebabs, and breads",
                "Connaught Place, New Delhi",
                28.6315, 77.2167, 4.8, 1420, 25, 35, 35.0, "₹₹₹",
                true, "20% OFF up to ₹100 | Code CRAVE20",
                "https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Butter Chicken", "Tender chicken tikka simmered in rich buttery tomato satin gravy (Serves 2)", 349.0, false, true, "Mains"),
                        new DemoItem("Murgh Malai Tikka", "Creamy chicken kebabs infused with green cardamom and mace (6 pcs)", 299.0, false, true, "Starters"),
                        new DemoItem("Mutton Rogan Josh", "Traditional Kashmiri slow-cooked mutton in aromatic ratanjot gravy", 399.0, false, true, "Mains"),
                        new DemoItem("Shahi Paneer", "Fresh cottage cheese in sweet and savory cashew almond gravy", 279.0, true, true, "Mains"),
                        new DemoItem("Dal Makhani", "Black lentils slow-simmered for 24 hours with butter and cream", 249.0, true, true, "Mains"),
                        new DemoItem("Garlic Butter Naan", "Clay oven baked flatbread brushed with garlic butter and herbs", 59.0, true, false, "Breads"),
                        new DemoItem("Rumali Roti", "Paper thin handkerchief flatbread cooked over an inverted wok", 39.0, true, false, "Breads"),
                        new DemoItem("Murgh Korma", "Classic Mughlai bone-in chicken braised with fried onions and yogurt", 329.0, false, false, "Mains"),
                        new DemoItem("Paneer Lababdar", "Grated and diced cottage cheese cooked in tomato and onion gravy", 269.0, true, false, "Mains"),
                        new DemoItem("Chicken Seekh Kebab", "Minced spiced chicken skewers char-grilled over glowing charcoal (4 pcs)", 289.0, false, true, "Starters"),
                        new DemoItem("Kakori Kebab", "Melt in mouth minced mutton skewers flavored with cloves and rose water", 349.0, false, false, "Starters"),
                        new DemoItem("Mughlai Paratha", "Crispy deep fried layered paratha stuffed with spiced egg and minced chicken", 119.0, false, false, "Breads"),
                        new DemoItem("Dum Aloo Kashmiri", "Baby potatoes simmered in fennel and dried ginger yogurt sauce", 229.0, true, false, "Mains"),
                        new DemoItem("Tandoori Roti", "Whole wheat bread baked in clay oven", 29.0, true, false, "Breads"),
                        new DemoItem("Laccha Paratha", "Multi-layered flaky whole wheat paratha baked to crisp perfection", 49.0, true, false, "Breads"),
                        new DemoItem("Murgh Kali Mirch", "Boneless chicken pieces tossed in cracked black peppercorn cream gravy", 329.0, false, false, "Mains"),
                        new DemoItem("Keema Naan with Gravy", "Naan bread stuffed with spiced minced mutton served with salan", 199.0, false, false, "Breads"),
                        new DemoItem("Mutton Korma", "Tender mutton cooked in traditional Awadhi style rich brown gravy", 419.0, false, false, "Mains"),
                        new DemoItem("Kadhai Paneer", "Paneer tossed with bell peppers and freshly crushed coriander seeds", 269.0, true, false, "Mains"),
                        new DemoItem("Chicken Reshmi Kebab", "Silken chicken breast cubes marinated in yogurt and cashew paste", 299.0, false, false, "Starters"),
                        new DemoItem("Subz Handi", "Assorted seasonal garden vegetables cooked in a clay pot with mild spices", 219.0, true, false, "Mains"),
                        new DemoItem("Zafrani Pulao", "Fragrant basmati rice infused with Kashmiri saffron and dry fruits", 179.0, true, false, "Rice"),
                        new DemoItem("Jeera Rice", "Basmati rice tempered with roasted cumin seeds and fresh coriander", 129.0, true, false, "Rice"),
                        new DemoItem("Gulab Jamun (2 pcs)", "Soft khoya dumplings deep fried and soaked in cardamom sugar syrup", 79.0, true, true, "Desserts"),
                        new DemoItem("Shahi Tukda", "Crispy fried bread slices steeped in saffron milk and rabdi", 99.0, true, false, "Desserts"),
                        new DemoItem("Phirni", "Traditional ground rice pudding served chilled in earthen pots", 89.0, true, false, "Desserts"),
                        new DemoItem("Mint Raita", "Thick curd whipped with roasted cumin and fresh garden mint", 59.0, true, false, "Sides"),
                        new DemoItem("Boondi Raita", "Crispy fried gram flour droplets soaked in seasoned curd", 59.0, true, false, "Sides")
                )
        ));

        // 2. Punjabi and Tandoori
        list.add(new DemoRestaurant(
                "Pind Punjab Tandoor",
                "Authentic rustic Punjabi dhabas flavors, loaded makhan, and charcoal tandoori sizzlers.",
                "Punjabi and Tandoori",
                "Authentic Punjabi dishes, heavy butter curries, and tandoori breads",
                "Sector 29, Gurugram",
                28.4682, 77.0620, 4.7, 1850, 30, 40, 40.0, "₹₹",
                true, "Free Lassi on orders above ₹399",
                "https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Amritsari Kulcha with Chole", "Crispy tandoori potato kulcha served with tangy pindi chole and tamarind chutney", 189.0, true, true, "Combos"),
                        new DemoItem("Tandoori Murgh Full", "Whole chicken marinated in mustard oil, Kashmiri mirch, and yogurt", 449.0, false, true, "Tandoor"),
                        new DemoItem("Tandoori Murgh Half", "Half chicken char-grilled in tandoor served with onions and mint dip", 249.0, false, true, "Tandoor"),
                        new DemoItem("Paneer Tikka Masala", "Charred paneer cubes simmered in spiced tomato gravy with butter", 269.0, true, true, "Mains"),
                        new DemoItem("Sarson Ka Saag & Makki Roti", "Traditional mustard greens with 2 maize flatbreads and white butter", 229.0, true, true, "Combos"),
                        new DemoItem("Dal Tadka Double Chaunk", "Yellow toor dal tempered twice with garlic, cumin, and whole dry red chillies", 179.0, true, false, "Mains"),
                        new DemoItem("Chole Bhature (2 pcs)", "Fluffy bhaturas with spiced chickpeas, pickled green chillies and raw onions", 149.0, true, true, "Combos"),
                        new DemoItem("Bhatura Single", "Hot puffed deep fried bread", 49.0, true, false, "Sides"),
                        new DemoItem("Pind Special Butter Naan", "Layered leavened bread slathered with generous churned butter", 55.0, true, false, "Breads"),
                        new DemoItem("Amritsari Fish Fry", "Crispy ajwain-spiced river sole fish fillets coated in gram flour batter", 349.0, false, true, "Starters"),
                        new DemoItem("Tandoori Soya Chaap", "Soya chunks marinated in tandoori spices and grilled over coals", 219.0, true, false, "Tandoor"),
                        new DemoItem("Malai Soya Chaap", "Mild cream and cashew marinated soya chaap grilled to perfection", 229.0, true, false, "Tandoor"),
                        new DemoItem("Kadhai Murgh", "Chicken pieces cooked with freshly roasted whole spices and crunchy onions", 319.0, false, false, "Mains"),
                        new DemoItem("Punjabi Kadhi Pakora", "Crispy onion fritters submerged in sour spiced curd and gram flour gravy", 179.0, true, false, "Mains"),
                        new DemoItem("Rajma Chawal Bowl", "Homestyle red kidney beans curry served with aromatic basmati rice", 169.0, true, true, "Bowls"),
                        new DemoItem("Dal Makhani Punjabi Style", "Slow cooked black dal with robust ginger garlic punch and white butter", 239.0, true, false, "Mains"),
                        new DemoItem("Tandoori Paneer Tikka", "Thick cottage cheese squares skewered with capsicum and onion", 259.0, true, true, "Tandoor"),
                        new DemoItem("Chicken Tikka Achari", "Boneless chicken marinated with tangy pickling spices and mustard", 289.0, false, false, "Tandoor"),
                        new DemoItem("Pudina Paratha", "Layered whole wheat paratha topped with sun-dried mint powder", 49.0, true, false, "Breads"),
                        new DemoItem("Stuffed Aloo Paratha", "Generously stuffed potato flatbread cooked on tawa with desi ghee", 89.0, true, false, "Breads"),
                        new DemoItem("Paneer Paratha", "Crumbled spiced paneer filled whole wheat paratha", 109.0, true, false, "Breads"),
                        new DemoItem("Gobhi Paratha", "Grated spiced cauliflower stuffed paratha with butter", 89.0, true, false, "Breads"),
                        new DemoItem("Sweet Punjabi Lassi", "Thick churned sweet yogurt drink served chilled with malai layer", 69.0, true, true, "Beverages"),
                        new DemoItem("Salted Masala Chaas", "Light buttermilk tempered with roasted cumin, mint and rock salt", 49.0, true, false, "Beverages"),
                        new DemoItem("Rabdi with Jalebi", "Crispy spiral jalebis dipped in syrup and served with rich rabdi", 119.0, true, true, "Desserts"),
                        new DemoItem("Malpua with Rabdi", "Cardamom flavored sweet pancakes smothered in condensed rabdi", 129.0, true, false, "Desserts"),
                        new DemoItem("Papad Roasted (2 pcs)", "Crispy lentil wafers roasted over open fire", 25.0, true, false, "Sides"),
                        new DemoItem("Sirka Pyaz & Chutney", "Pickled baby shallots in beetroot vinegar with spicy coriander dip", 20.0, true, false, "Sides")
                )
        ));

        // 3. Biryani
        list.add(new DemoRestaurant(
                "Behrouz Royal Biryani",
                "Legendary dum-cooked biryanis layered with fragrant basmati, saffron, and tender meats.",
                "Biryani",
                "Authentic royal dum biryanis and accompanying salans and raitas",
                "Koramangala, Bengaluru",
                12.9352, 77.6245, 4.9, 3200, 25, 35, 30.0, "₹₹₹",
                true, "FLAT ₹150 OFF | Code WELCOME150",
                "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Dum Gosht Biryani", "Tender mutton pieces marinated in royal spices dum cooked with aged basmati rice", 389.0, false, true, "Mutton Biryani"),
                        new DemoItem("Royal Murgh Biryani", "Succulent chicken marinated in Awadhi spices layered with saffron rice (Serves 1-2)", 329.0, false, true, "Chicken Biryani"),
                        new DemoItem("Paneer Subz Dum Biryani", "Paneer cubes and garden vegetables layered with spiced basmati and caramelized onions", 249.0, true, true, "Veg Biryani"),
                        new DemoItem("Lucknowi Chicken Biryani", "Delicately spiced chicken biryani cooked with subtle rose water and saffron notes", 339.0, false, false, "Chicken Biryani"),
                        new DemoItem("Kolkata Chicken Biryani with Egg", "Fragrant rice with succulent chicken, golden fried potato, and boiled egg", 299.0, false, true, "Chicken Biryani"),
                        new DemoItem("Hyderabadi Mutton Biryani", "Spicy kacchi dum mutton biryani with robust southern spices", 419.0, false, true, "Mutton Biryani"),
                        new DemoItem("Egg Dum Biryani", "Golden roasted boiled eggs layered with spicy masala rice and fried onions", 219.0, false, false, "Egg Biryani"),
                        new DemoItem("Kathal Dum Biryani", "Tender jackfruit pieces cooked like mutton in royal whole spices", 239.0, true, false, "Veg Biryani"),
                        new DemoItem("Murgh Tikka Biryani", "Boneless smoky chicken tikka tossed in spicy gravy and layered with biryani rice", 349.0, false, true, "Chicken Biryani"),
                        new DemoItem("Prawn Dum Biryani", "Juicy marinated prawns slow cooked with coastal spices and basmati rice", 449.0, false, false, "Seafood Biryani"),
                        new DemoItem("Royal Chicken Seekh Biryani", "Charcoal grilled chicken seekh kebabs embedded in saffron dum rice", 359.0, false, false, "Chicken Biryani"),
                        new DemoItem("Subz Falafel Biryani", "Crispy herb falafels nestled on spiced aromatic basmati rice", 229.0, true, false, "Veg Biryani"),
                        new DemoItem("Mirchi Ka Salan", "Traditional Hyderabadi peanut, sesame, and green chilli curry accompaniment", 49.0, true, false, "Accompaniments"),
                        new DemoItem("Burani Raita", "Garlic infused chilled yogurt sprinkled with roasted cumin and chilli powder", 49.0, true, true, "Accompaniments"),
                        new DemoItem("Cucumber Mint Raita", "Refreshing grated cucumber in salted mint curd", 49.0, true, false, "Accompaniments"),
                        new DemoItem("Chicken 65 Biryani Bowl", "Crispy spiced chicken 65 bites topped over fragrant dum biryani rice", 279.0, false, true, "Biryani Bowls"),
                        new DemoItem("Mutton Boti Kebab", "Tender mutton boneless cubes skewered and roasted over embers (6 pcs)", 349.0, false, false, "Kebabs"),
                        new DemoItem("Galouti Kebab with Sheermal", "Melt in mouth minced patties served with warm saffron flatbread", 329.0, false, true, "Kebabs"),
                        new DemoItem("Chicken Chapli Kebab", "Peshawari style shallow fried chicken patties with pomegranate seeds (2 pcs)", 279.0, false, false, "Kebabs"),
                        new DemoItem("Zafrani Kheer", "Rich rice and milk pudding flavored with saffron strands and pistachios", 89.0, true, true, "Desserts"),
                        new DemoItem("Gulab Jamun in Rose Syrup", "Khoya dumplings drenched in edible rose petal sugar syrup (2 pcs)", 79.0, true, false, "Desserts"),
                        new DemoItem("Angoori Jamun", "Bite-sized baby gulab jamuns served with thickened rabdi", 89.0, true, false, "Desserts"),
                        new DemoItem("Badam Phirni", "Chilled ground rice pudding loaded with crushed almonds", 99.0, true, false, "Desserts"),
                        new DemoItem("Kesar Pista Thandai", "Cooling milk beverage infused with crushed almonds, fennel and melon seeds", 99.0, true, false, "Beverages"),
                        new DemoItem("Roasted Papad Plate", "Crispy papad seasoned with chaat masala", 30.0, true, false, "Accompaniments"),
                        new DemoItem("Sirka Pyaz Extra", "Beetroot soaked pickled onions", 20.0, true, false, "Accompaniments"),
                        new DemoItem("Salan Gravy Extra", "Extra bowl of rich peanut salan", 39.0, true, false, "Accompaniments"),
                        new DemoItem("Boiled Egg Single", "Farm fresh boiled egg with sprinkle of chaat masala", 25.0, false, false, "Accompaniments")
                )
        ));

        // 4. South Indian
        list.add(new DemoRestaurant(
                "Dakshin Bhavan",
                "Crispy golden dosas, fluffy steamed idlis, and authentic filter coffee from the southern coast.",
                "South Indian",
                "Traditional vegetarian South Indian tiffin, dosas, and rice specialties",
                "Matunga, Mumbai",
                19.0269, 72.8553, 4.8, 2400, 20, 30, 25.0, "₹",
                true, "15% OFF on morning breakfast",
                "https://images.unsplash.com/photo-1610192244261-3f33de3f55e4?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Mysore Masala Dosa", "Crispy rice crepe spread with fiery red chutney and spiced potato masala", 129.0, true, true, "Dosas"),
                        new DemoItem("Ghee Roast Masala Dosa", "Dosa roasted in pure aromatic ghee until deep golden and crispy", 149.0, true, true, "Dosas"),
                        new DemoItem("Plain Paper Dosa", "Large extra-thin and crispy crepe served with sambar and trio of chutneys", 99.0, true, false, "Dosas"),
                        new DemoItem("Rava Onion Dosa", "Semolina and rice flour crepe studded with chopped onions and green chillies", 139.0, true, false, "Dosas"),
                        new DemoItem("Cheese Burst Dosa", "Crispy dosa filled with gooey melted mozzarella and potato mash", 169.0, true, false, "Dosas"),
                        new DemoItem("Steamed Idli (2 pcs)", "Soft and fluffy fermented rice cakes served piping hot with lentil stew", 69.0, true, true, "Tiffin"),
                        new DemoItem("Ghee Podi Idli (12 mini)", "Bite-sized idlis tossed in pure desi ghee and spicy gunpowder podi", 119.0, true, true, "Tiffin"),
                        new DemoItem("Medu Vada (2 pcs)", "Crispy golden lentil doughnuts with crunchy exterior and soft interior", 79.0, true, true, "Tiffin"),
                        new DemoItem("Idli Vada Combo", "One fluffy steamed idli and one crispy medu vada with sambar", 99.0, true, true, "Combos"),
                        new DemoItem("Onion Uttapam", "Thick savory pancake topped with caramelized red onions and coriander", 119.0, true, false, "Uttapams"),
                        new DemoItem("Tomato Capsicum Uttapam", "Thick rice pancake loaded with diced tomatoes and bell peppers", 129.0, true, false, "Uttapams"),
                        new DemoItem("Mixed Veg Uttapam", "Hearty pancake topped with carrots, peas, onions, and chillies", 139.0, true, false, "Uttapams"),
                        new DemoItem("Bisi Bele Bath with Boondi", "Spiced Karnataka lentil and rice khichdi served with crispy boondi and papad", 149.0, true, true, "Rice Bowls"),
                        new DemoItem("Curd Rice with Tadka", "Cooling rice mixed with tempered curd, mustard seeds, ginger, and pomegranate", 119.0, true, false, "Rice Bowls"),
                        new DemoItem("Lemon Rice", "Tangy turmeric basmati rice tempered with peanuts and curry leaves", 109.0, true, false, "Rice Bowls"),
                        new DemoItem("Tomato Rice", "Flavorful southern rice tossed with ripe tomatoes and whole spices", 109.0, true, false, "Rice Bowls"),
                        new DemoItem("Appam with Veg Stew (2 pcs)", "Lacy fermented rice hoppers served with mild coconut milk vegetable stew", 159.0, true, false, "Combos"),
                        new DemoItem("Malabar Parotta with Kurma", "Flaky layered Kerala flatbread served with mixed vegetable kurma", 149.0, true, true, "Combos"),
                        new DemoItem("Rasam Vada (2 pcs)", "Crispy lentil vadas submerged in tangy pepper and tamarind rasam", 89.0, true, false, "Tiffin"),
                        new DemoItem("Sambar Vada (2 pcs)", "Hot medu vadas soaked in piping hot vegetable sambar", 89.0, true, false, "Tiffin"),
                        new DemoItem("South Indian Filter Coffee", "Authentic chicory blend brewed coffee frothed with hot milk in dabarah", 49.0, true, true, "Beverages"),
                        new DemoItem("Chukku Kaapi", "Spiced dry ginger and jaggery black herbal coffee", 49.0, true, false, "Beverages"),
                        new DemoItem("Rava Kesari Halwa", "Semolina sweet dessert infused with saffron, ghee, and cashew nuts", 69.0, true, true, "Desserts"),
                        new DemoItem("Mysore Pak", "Melt in mouth gram flour and pure ghee traditional fudge", 79.0, true, false, "Desserts"),
                        new DemoItem("Extra Sambar Bowl", "Generous serving of fresh drumstick and vegetable sambar", 30.0, true, false, "Sides"),
                        new DemoItem("Coconut Chutney Cup", "Freshly ground coconut chutney with mustard curry leaf tadka", 20.0, true, false, "Sides"),
                        new DemoItem("Tomato Garlic Chutney", "Spicy roasted tomato and garlic dip", 20.0, true, false, "Sides"),
                        new DemoItem("Gunpowder Ghee (Milagai Podi)", "Spicy roasted lentil powder blended with warm clarified butter", 35.0, true, false, "Sides")
                )
        ));

        // 5. Pizza
        list.add(new DemoRestaurant(
                "Crust & Co. Artisanal Pizza",
                "Hand-tossed sourdough pizzas with imported San Marzano tomatoes and fior di latte cheese.",
                "Pizza",
                "Authentic sourdough and wood-fired artisanal pizzas and sides",
                "Indiranagar, Bengaluru",
                12.9784, 77.6408, 4.7, 1920, 25, 35, 35.0, "₹₹",
                true, "Buy 1 Get 1 on Medium Pizzas",
                "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Margherita Classic 10\"", "San Marzano tomato sauce, fresh buffalo mozzarella, basil leaves and olive oil", 249.0, true, true, "Pizzas"),
                        new DemoItem("Pepperoni Feast 10\"", "Smoky spicy pork pepperoni slices with melted mozzarella on sourdough crust", 399.0, false, true, "Pizzas"),
                        new DemoItem("Smokey BBQ Chicken Pizza", "Tender BBQ chicken chunks, caramelized red onions and smoked gouda cheese", 369.0, false, true, "Pizzas"),
                        new DemoItem("Truffle Mushroom Bianco", "White base with wild forest mushrooms, roasted garlic, thyme and white truffle oil", 379.0, true, true, "Pizzas"),
                        new DemoItem("Farmhouse Supreme", "Crisp bell peppers, sweet corn, mushrooms, black olives and red onions", 329.0, true, false, "Pizzas"),
                        new DemoItem("Fiery Peri Peri Paneer", "Cottage cheese chunks tossed in African peri peri rub with red paprika and jalapeños", 319.0, true, true, "Pizzas"),
                        new DemoItem("Quattro Formaggi (Four Cheese)", "Mozzarella, creamy gorgonzola, parmesan shavings and yellow cheddar", 389.0, true, false, "Pizzas"),
                        new DemoItem("Chicken Tikka Delight", "Clay oven roasted chicken tikka, bell peppers and spiced tomato makhani drizzle", 349.0, false, false, "Pizzas"),
                        new DemoItem("Garden Fresh Veggie", "Zucchini ribbons, cherry tomatoes, baby spinach and ricotta dollops", 289.0, true, false, "Pizzas"),
                        new DemoItem("Spicy Jalapeño & Olive", "Pickled jalapeños, Spanish black olives, feta cheese and chilli flakes", 299.0, true, false, "Pizzas"),
                        new DemoItem("Meat Lovers Loaded 10\"", "Chicken sausages, spicy pepperoni, smoked chicken ham and minced lamb", 449.0, false, true, "Pizzas"),
                        new DemoItem("Pesto Chicken & Sundried Tomato", "Basil pesto base with grilled chicken, sundried tomatoes and toasted pine nuts", 379.0, false, false, "Pizzas"),
                        new DemoItem("Classic Garlic Breadsticks", "Freshly baked sourdough breadsticks brushed with garlic butter and herbs", 119.0, true, false, "Sides"),
                        new DemoItem("Cheesy Stuffed Garlic Bread", "Crusty bread stuffed with molten mozzarella, sweet corn and pickled jalapeños", 169.0, true, true, "Sides"),
                        new DemoItem("Peri Peri Cheesy Dip", "Creamy cheese dip with spicy peri peri seasoning", 39.0, true, false, "Dips"),
                        new DemoItem("Garlic Herb Dip", "Creamy mayonnaise dip infused with roasted garlic and Italian parsley", 39.0, true, false, "Dips"),
                        new DemoItem("BBQ Chicken Wings (6 pcs)", "Crispy roasted wings glazed with sticky honey barbecue sauce", 219.0, false, true, "Starters"),
                        new DemoItem("Peri Peri Chicken Wings (6 pcs)", "Spicy oven baked wings dusted in hot African birds eye chilli rub", 219.0, false, false, "Starters"),
                        new DemoItem("Classic Caesar Salad", "Crispy romaine lettuce, herb croutons, parmesan shavings and creamy dressing", 189.0, true, false, "Salads"),
                        new DemoItem("Mediterranean Greek Salad", "Cucumber, vine tomatoes, kalamata olives, diced bell peppers and feta slab", 199.0, true, false, "Salads"),
                        new DemoItem("Choco Lava Cake", "Warm chocolate sponge cake with molten chocolate core flowing from center", 99.0, true, true, "Desserts"),
                        new DemoItem("Red Velvet Lava Cake", "Ruby red sponge cake with molten white chocolate cream cheese center", 109.0, true, false, "Desserts"),
                        new DemoItem("Tiramisu Jar", "Espresso soaked ladyfingers layered with whipped mascarpone cream", 149.0, true, true, "Desserts"),
                        new DemoItem("Double Chocolate Brownie", "Fudgy Belgian dark chocolate brownie with chocolate chips", 99.0, true, false, "Desserts"),
                        new DemoItem("Coke Zero 330ml", "Chilled zero sugar Coca-Cola can", 49.0, true, false, "Beverages"),
                        new DemoItem("Sprite 330ml", "Refreshing lemon-lime carbonated soda can", 49.0, true, false, "Beverages"),
                        new DemoItem("Ginger Ale 330ml", "Spiced sparkling ginger beverage", 69.0, true, false, "Beverages"),
                        new DemoItem("Peach Iced Tea 300ml", "Brewed black tea infused with sweet peach syrup and mint", 79.0, true, false, "Beverages")
                )
        ));

        // 6. Italian and Pasta
        list.add(new DemoRestaurant(
                "Pasta Fresca & Italian Trattoria",
                "Handcrafted fresh pasta, authentic Italian sauces, and wood-fired oven antipasti.",
                "Italian and Pasta",
                "Artisanal pastas, rich sauces, risottos, and Italian desserts",
                "Bandra West, Mumbai",
                19.0596, 72.8295, 4.6, 980, 30, 40, 40.0, "₹₹₹",
                true, "Complimentary Bruschetta above ₹599",
                "https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Penne Alfredo with Wild Mushrooms", "Penne tossed in velvety parmesan butter cream sauce with sauteed cremini mushrooms", 299.0, true, true, "Pasta"),
                        new DemoItem("Spaghetti Aglio e Olio Peperoncino", "Classic spaghetti tossed in extra virgin olive oil, golden garlic and red chilli flakes", 269.0, true, true, "Pasta"),
                        new DemoItem("Fettuccine Carbonara", "Egg ribbon pasta tossed with crispy bacon lardons, egg yolk and pecorino romano", 349.0, false, true, "Pasta"),
                        new DemoItem("Penne Arrabbiata Piccante", "Spicy plum tomato sauce simmered with garlic, basil, and red pepper flakes", 269.0, true, false, "Pasta"),
                        new DemoItem("Fusilli Pesto Genovese", "Spiral pasta coated with fragrant basil, garlic, pine nuts, and extra virgin olive oil", 299.0, true, false, "Pasta"),
                        new DemoItem("Lasagna Bolognese (Mutton)", "Layered fresh pasta sheets with slow-cooked minced mutton ragù and bechamel sauce", 399.0, false, true, "Baked Pasta"),
                        new DemoItem("Baked Spinach & Ricotta Lasagna", "Fresh pasta layered with creamed spinach, herb ricotta, and marinara sauce", 329.0, true, false, "Baked Pasta"),
                        new DemoItem("Ravioli di Ricotta e Spinaci", "Handmade pasta pillows filled with ricotta and spinach in sage butter sauce", 339.0, true, true, "Fresh Pasta"),
                        new DemoItem("Gnocchi al Pomodoro", "Soft potato dumplings tossed in fresh San Marzano tomato sauce with buffalo mozzarella", 299.0, true, false, "Fresh Pasta"),
                        new DemoItem("Spaghetti with Meatballs", "Al dente spaghetti topped with juicy minced chicken meatballs in rich marinara", 369.0, false, false, "Pasta"),
                        new DemoItem("Creamy Pesto Penne Chicken", "Tender grilled chicken strips and penne tossed in rich basil cream sauce", 349.0, false, true, "Pasta"),
                        new DemoItem("Maccheroni Quattro Formaggi", "Macaroni coated in molten fontina, gorgonzola, parmesan, and cheddar cheese", 319.0, true, false, "Pasta"),
                        new DemoItem("Classic Tomato Basil Bruschetta (4 pcs)", "Toasted sourdough slices topped with diced plum tomatoes, garlic and olive oil", 179.0, true, true, "Antipasti"),
                        new DemoItem("Wild Mushroom Truffle Bruschetta (4 pcs)", "Sautéed wild mushrooms and creamy mascarpone on garlic crostini", 219.0, true, false, "Antipasti"),
                        new DemoItem("Cheesy Garlic Sourdough", "Toasted artisan sourdough loaded with mozzarella and garlic butter", 169.0, true, false, "Antipasti"),
                        new DemoItem("Minestrone Primavera Soup", "Hearty Italian vegetable broth with pasta, beans, and fresh herbs", 149.0, true, false, "Soups"),
                        new DemoItem("Zuppa di Funghi", "Creamy roasted wild mushroom soup finished with white truffle oil", 169.0, true, false, "Soups"),
                        new DemoItem("Caprese Salad with Buffalo Mozzarella", "Fresh sliced tomatoes, buffalo mozzarella and sweet basil leaves with balsamic glaze", 249.0, true, true, "Salads"),
                        new DemoItem("Arancini Mozzarella Balls (4 pcs)", "Crispy golden risotto balls stuffed with gooey molten cheese", 219.0, true, true, "Antipasti"),
                        new DemoItem("Polenta Fries with Truffle Mayo", "Crispy cornmeal fries seasoned with rosemary and served with truffle dip", 189.0, true, false, "Antipasti"),
                        new DemoItem("Classic Venetian Tiramisu", "Savoiardi ladyfingers soaked in espresso layered with mascarpone cream and cocoa", 169.0, true, true, "Desserts"),
                        new DemoItem("Panna Cotta al Limone", "Silky cooked cream dessert with tart lemon curd and berry compote", 139.0, true, false, "Desserts"),
                        new DemoItem("Sicilian Cannoli (2 pcs)", "Crispy pastry shells filled with sweetened sweet ricotta and chocolate chips", 149.0, true, false, "Desserts"),
                        new DemoItem("Affogato al Caffe", "Scoop of artisan vanilla gelato drowned in a hot shot of espresso", 119.0, true, false, "Desserts"),
                        new DemoItem("Sparkling San Pellegrino 500ml", "Imported Italian sparkling natural mineral water", 129.0, true, false, "Beverages"),
                        new DemoItem("Iced Lemon Mint Cooler", "Fresh lemon juice, muddled mint and sparkling water", 99.0, true, false, "Beverages"),
                        new DemoItem("Parmesan Cheese Extra", "Freshly grated 24-month aged Parmigiano Reggiano cup", 40.0, true, false, "Sides"),
                        new DemoItem("Extra Truffle Oil Drizzle", "Fragrant white truffle infused extra virgin olive oil shot", 50.0, true, false, "Sides")
                )
        ));

        // 7. Burgers and American Fast Food
        list.add(new DemoRestaurant(
                "Smashville Burgers & Shakes",
                "Crispy edge smash burgers, buttermilk fried chicken, and thick custard milkshakes.",
                "Burgers and American Fast Food",
                "Smash burgers, fried chicken sandwiches, loaded fries, and thick shakes",
                "HSR Layout, Bengaluru",
                12.9121, 77.6446, 4.7, 2100, 20, 30, 30.0, "₹₹",
                true, "Free Peri Peri Fries with any Double Burger",
                "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Classic Smash Cheeseburger", "Single seared crispy edge patty with melted American cheddar, pickles and house sauce", 189.0, false, true, "Burgers"),
                        new DemoItem("Double Double Bacon Smash", "Two seared beef/chicken patties, crispy bacon strips, double cheese and grilled onions", 299.0, false, true, "Burgers"),
                        new DemoItem("The Truffle & Swiss Melt", "Seared smashed patty topped with sautéed portobello mushrooms and melted Swiss cheese", 269.0, false, false, "Burgers"),
                        new DemoItem("Crispy Buttermilk Fried Chicken Burger", "Spiced fried chicken thigh, creamy coleslaw, dill pickles and brioche bun", 229.0, false, true, "Chicken Burgers"),
                        new DemoItem("Nashville Hot Chicken Burger", "Fiery cayenne oil-dipped crispy chicken, comeback sauce and jalapeño slaw", 249.0, false, true, "Chicken Burgers"),
                        new DemoItem("Spicy Mexican Black Bean Burger", "Crispy black bean and corn patty with avocado mash, salsa, and chipotle mayo", 199.0, true, false, "Veg Burgers"),
                        new DemoItem("Crispy Paneer Makhani Burger", "Panko crusted cottage cheese steak coated in rich makhani mayo sauce", 189.0, true, true, "Veg Burgers"),
                        new DemoItem("Double Deck BBQ Tenderloin Burger", "Two grilled patties brushed with smoky Texas BBQ sauce and onion rings", 349.0, false, false, "Burgers"),
                        new DemoItem("Peri Peri Crispy Chicken Burger", "Fried chicken breast tossed in zesty peri peri seasoning with cheese slice", 219.0, false, false, "Chicken Burgers"),
                        new DemoItem("Mushroom & Smoked Cheddar Burger", "Charred vegetable patty with grilled mushrooms and aged cheddar", 219.0, true, false, "Veg Burgers"),
                        new DemoItem("Classic Salted French Fries", "Golden crisp potato fries tossed in sea salt", 99.0, true, false, "Fries & Sides"),
                        new DemoItem("Peri Peri Crinkle Fries", "Crinkle cut crispy fries generously coated with fiery peri peri seasoning", 119.0, true, true, "Fries & Sides"),
                        new DemoItem("Truffle Parmesan Loaded Fries", "Skinny fries drizzled with truffle oil, garlic aioli and parmesan cheese", 179.0, true, true, "Loaded Fries"),
                        new DemoItem("Cheesy Bacon Loaded Fries", "Hot fries smothered in molten cheddar cheese sauce and crispy bacon bits", 199.0, false, true, "Loaded Fries"),
                        new DemoItem("Crispy Onion Rings with Chipotle Mayo", "Thick cut beer battered sweet onion rings fried to deep golden crunch", 129.0, true, false, "Fries & Sides"),
                        new DemoItem("Chicken Nuggets (8 pcs)", "Bite-sized crispy breaded chicken breast nuggets with honey mustard", 159.0, false, true, "Starters"),
                        new DemoItem("Buffalo Hot Chicken Tenders (4 pcs)", "Crispy tender strips coated in classic spicy buffalo pepper sauce", 189.0, false, true, "Starters"),
                        new DemoItem("Honey Mustard Dip", "Sweet and tangy coarse grain mustard dip", 35.0, true, false, "Dips"),
                        new DemoItem("Chipotle Mayo Dip", "Smoky roasted jalapeño and garlic mayonnaise", 35.0, true, false, "Dips"),
                        new DemoItem("Thick Chocolate Fudge Shake", "Hand spun vanilla custard blended with Belgian dark chocolate fudge", 149.0, true, true, "Shakes"),
                        new DemoItem("Salted Caramel Pretzel Shake", "Creamy shake with gooey salted caramel and crushed pretzel pieces", 169.0, true, false, "Shakes"),
                        new DemoItem("Oreo Cookie Crunch Shake", "Rich milkshake loaded with whole crushed Oreo cookies and chocolate drizzle", 159.0, true, true, "Shakes"),
                        new DemoItem("Strawberry Shortcake Shake", "Fresh strawberry purée blended with sweet cream and biscuit crumbs", 149.0, true, false, "Shakes"),
                        new DemoItem("Cold Brew Vanilla Float", "Bold cold brewed coffee topped with a scoop of vanilla bean ice cream", 139.0, true, false, "Beverages"),
                        new DemoItem("Classic American Lemonade", "Freshly squeezed lemon juice with simple cane sugar syrup", 79.0, true, false, "Beverages"),
                        new DemoItem("Chilled Soda Can 300ml", "Choice of carbonated beverage", 49.0, true, false, "Beverages"),
                        new DemoItem("Cheddar Cheese Slice Extra", "Melted American cheddar slice", 30.0, true, false, "Add-ons"),
                        new DemoItem("Dill Pickles Extra", "Tangy crunchy crinkle-cut dill pickles", 20.0, true, false, "Add-ons")
                )
        ));

        // 8. Chinese
        list.add(new DemoRestaurant(
                "Dragon Wok House",
                "Indo-Chinese and Cantonese wok specialties, fiery schezwan curries, and steamed dim sums.",
                "Chinese",
                "Classic wok noodles, fried rice, dim sums, and spicy gravies",
                "Park Street, Kolkata",
                22.5535, 88.3512, 4.7, 2300, 25, 35, 30.0, "₹₹",
                true, "20% OFF on all Wok Bowls",
                "https://images.unsplash.com/photo-1525755662778-989d0524087e?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Chilli Chicken Dry (Kolkata Style)", "Boneless diced chicken tossed with green chillies, onions, garlic and dark soy", 259.0, false, true, "Starters"),
                        new DemoItem("Kung Pao Chicken with Peanuts", "Diced chicken wok-tossed with dried red chillies, bell peppers, and roasted peanuts", 289.0, false, true, "Mains"),
                        new DemoItem("Chicken Manchurian Gravy", "Crispy minced chicken balls cooked in savory ginger, coriander, and garlic sauce", 249.0, false, true, "Mains"),
                        new DemoItem("Crispy Honey Chilli Lotus Stem", "Sliced crunchy lotus root glazed in sweet chilli and toasted sesame sauce", 219.0, true, true, "Starters"),
                        new DemoItem("Veg Spring Rolls (4 pcs)", "Crispy thin wrappers filled with seasoned cabbage, carrots, and spring onions", 149.0, true, false, "Starters"),
                        new DemoItem("Chilli Paneer Gravy", "Cubes of cottage cheese tossed with capsicum and spicy chilli garlic sauce", 239.0, true, true, "Mains"),
                        new DemoItem("Steamed Chicken Dim Sums (6 pcs)", "Translucent wrappers filled with seasoned juicy chicken and scallions", 189.0, false, true, "Dim Sums"),
                        new DemoItem("Crystal Veg Truffle Dumplings (6 pcs)", "Glass wrappers stuffed with shiitake mushrooms, water chestnuts and truffle oil", 199.0, true, false, "Dim Sums"),
                        new DemoItem("Hakka Noodles Veg", "Wok-tossed thin egg-free noodles with julienned vegetables and light soy sauce", 169.0, true, false, "Noodles"),
                        new DemoItem("Egg Hakka Noodles", "Classic stir fried noodles with scrambled eggs and crunchy scallions", 189.0, false, true, "Noodles"),
                        new DemoItem("Chilli Garlic Chicken Noodles", "Spicy noodles tossed in fiery garlic paste and shredded chicken", 219.0, false, true, "Noodles"),
                        new DemoItem("Schezwan Fried Rice Veg", "Fluffy rice wok-tossed in homemade spicy red Schezwan pepper sauce", 179.0, true, false, "Rice"),
                        new DemoItem("Burnt Garlic Chicken Fried Rice", "Fragrant rice tossed with golden fried garlic bits and juicy chicken pieces", 229.0, false, true, "Rice"),
                        new DemoItem("Wok Tossed Singju Noodles", "Spicy flat noodles tossed with vegetables and oriental seasoning", 199.0, true, false, "Noodles"),
                        new DemoItem("Sweet Corn Chicken Soup", "Creamy corn kernel soup cooked with egg drop ribbons and minced chicken", 139.0, false, false, "Soups"),
                        new DemoItem("Veg Manchow Soup with Fried Noodles", "Thick dark savory soup packed with mushrooms and topped with crispy noodles", 129.0, true, true, "Soups"),
                        new DemoItem("Hot and Sour Chicken Soup", "Zesty broth with bamboo shoots, chicken strips, tofu, and vinegar punch", 139.0, false, false, "Soups"),
                        new DemoItem("Crispy Thread Paneer", "Paneer sticks wrapped in crunchy noodle threads and deep fried", 229.0, true, false, "Starters"),
                        new DemoItem("General Tso's Crispy Chicken", "Sweet and spicy battered chicken tossed in ginger garlic orange glaze", 279.0, false, false, "Mains"),
                        new DemoItem("Black Pepper Sliced Fish", "Basa fillets wok-tossed with crushed black peppercorns and scallions", 329.0, false, false, "Mains"),
                        new DemoItem("Prawns in Butter Garlic Sauce", "Juicy prawns bathed in a light velvety butter and roasted garlic broth", 369.0, false, true, "Mains"),
                        new DemoItem("Mapo Tofu (Veg)", "Silken tofu simmered in spicy fermented black bean and Sichuan pepper sauce", 239.0, true, false, "Mains"),
                        new DemoItem("Stir-Fried Asian Greens in Oyster Sauce", "Broccoli, bok choy, and snow peas wok tossed in savory glaze", 219.0, true, false, "Mains"),
                        new DemoItem("Darsaan with Vanilla Ice Cream", "Crispy fried honey-glazed flat noodles topped with vanilla ice cream", 129.0, true, true, "Desserts"),
                        new DemoItem("Date Pancakes with Honey", "Warm thin pancakes stuffed with sweet date paste and sesame seeds", 119.0, true, false, "Desserts"),
                        new DemoItem("Fortune Cookies (3 pcs)", "Crisp vanilla cookies with surprise fortune quotes inside", 49.0, true, false, "Desserts"),
                        new DemoItem("Schezwan Dip", "Fiery red pepper and garlic sauce cup", 25.0, true, false, "Sides"),
                        new DemoItem("Chilli Vinegar Dip", "Spiced green chillies steeped in rice vinegar", 15.0, true, false, "Sides")
                )
        ));

        // 9. Asian and Sushi
        list.add(new DemoRestaurant(
                "Zen Sushi & Asian Kitchen",
                "Authentic Japanese sushi rolls, rich broth ramens, and teppanyaki delicacies.",
                "Asian and Sushi",
                "Artisan maki rolls, nigiri, piping hot ramen bowls, and Japanese curries",
                "DLF Cyber City, Gurugram",
                28.4952, 77.0894, 4.9, 1150, 30, 45, 49.0, "₹₹₹",
                true, "Complimentary Edamame on orders above ₹899",
                "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Salmon Avocado Uramaki (8 pcs)", "Norwegian salmon, ripe hass avocado, toasted sesame seeds and seasoned rice", 499.0, false, true, "Sushi Rolls"),
                        new DemoItem("Spicy Tuna Roll (8 pcs)", "Fresh yellowfin tuna tossed in sriracha togarashi mayo with cucumber", 479.0, false, true, "Sushi Rolls"),
                        new DemoItem("California Crab Roll (8 pcs)", "Crab stick, avocado, cucumber and orange tobiko flying fish roe", 449.0, false, false, "Sushi Rolls"),
                        new DemoItem("Crispy Tempura Prawn Roll (8 pcs)", "Golden fried prawn tempura with sweet unagi glaze and crunchy flakes", 469.0, false, true, "Sushi Rolls"),
                        new DemoItem("Asparagus & Cream Cheese Roll (8 pcs)", "Blanched asparagus spears with philadelphia cream cheese and tanuki crisps", 369.0, true, true, "Veg Sushi"),
                        new DemoItem("Crispy Avocado Cucumber Roll (8 pcs)", "Hass avocado, crunchy cucumber, spicy vegan mayo and white sesame", 349.0, true, false, "Veg Sushi"),
                        new DemoItem("Tuna Sashimi (5 slices)", "Prime grade raw yellowfin tuna sashimi served with wasabi and pickled gari", 549.0, false, false, "Sashimi"),
                        new DemoItem("Salmon Nigiri (4 pcs)", "Fresh sliced salmon hand-pressed over vinegared sushi rice balls", 499.0, false, true, "Nigiri"),
                        new DemoItem("Steamed Sea Salt Edamame", "Warm soybean pods tossed in Japanese mineral sea salt", 229.0, true, true, "Starters"),
                        new DemoItem("Spicy Garlic Chilli Edamame", "Soybeans pan-seared in roasted garlic and spicy shichimi pepper oil", 249.0, true, false, "Starters"),
                        new DemoItem("Pork Chashu Ramen", "Rich 12-hour pork tonkotsu broth, braised chashu, soft boiled ajitsuke egg, and nori", 429.0, false, true, "Ramen"),
                        new DemoItem("Spicy Miso Chicken Ramen", "Fermented miso chicken broth, pulled chicken, bamboo shoots, and scallions", 399.0, false, true, "Ramen"),
                        new DemoItem("Truffle Shoyu Veg Ramen", "Rich shiitake mushroom and soy broth, bok choy, tofu, sweet corn and truffle oil", 369.0, true, false, "Ramen"),
                        new DemoItem("Prawn Tempura (4 pcs)", "Tiger prawns dipped in light tempura batter and fried crisp with tensuyu dip", 389.0, false, true, "Starters"),
                        new DemoItem("Chicken Yakitori Skewers (3 pcs)", "Char-grilled skewered chicken thighs glazed in sweet mirin soy glaze", 289.0, false, false, "Starters"),
                        new DemoItem("Tofu Teriyaki Donburi Bowl", "Crispy pan-seared tofu over steamed Japanese rice with glazed vegetables", 319.0, true, false, "Rice Bowls"),
                        new DemoItem("Chicken Teriyaki Rice Bowl", "Grilled chicken breast in sweet teriyaki glaze served with sticky rice", 349.0, false, true, "Rice Bowls"),
                        new DemoItem("Salmon Teriyaki Bowl", "Pan-roasted salmon fillet glazed with teriyaki sauce over sticky rice", 489.0, false, false, "Rice Bowls"),
                        new DemoItem("Japanese Chicken Katsu Curry", "Panko crusted fried chicken cutlet with rich aromatic Japanese curry sauce", 389.0, false, true, "Mains"),
                        new DemoItem("Kimchi Fried Rice with Fried Egg", "Spicy fermented cabbage fried rice topped with a runny sunny side up egg", 299.0, false, false, "Rice Bowls"),
                        new DemoItem("Gyoza Chicken Pan-Fried (6 pcs)", "Crisp bottom pan-fried dumplings filled with minced chicken and ginger", 269.0, false, true, "Dim Sums"),
                        new DemoItem("Veg Gyoza (6 pcs)", "Pan-fried Japanese dumplings packed with cabbage, mushrooms and spring onions", 239.0, true, false, "Dim Sums"),
                        new DemoItem("Traditional Miso Soup", "Fermented soybean paste soup with silken tofu, wakame seaweed and scallions", 149.0, true, false, "Soups"),
                        new DemoItem("Seaweed Salad (Wakame)", "Marinated green seaweed ribbons with sweet sesame dressing", 229.0, true, false, "Salads"),
                        new DemoItem("Matcha Green Tea Ice Cream", "Earthy and creamy Japanese ceremonial grade green tea ice cream", 139.0, true, true, "Desserts"),
                        new DemoItem("Japanese Mochi Ice Cream (3 pcs)", "Soft sweet pounded rice dough filled with assorted gelato flavors", 189.0, true, true, "Desserts"),
                        new DemoItem("Wasabi & Pickled Ginger Extra", "Grated green wasabi paste and sweet pickled pink ginger slices", 35.0, true, false, "Sides"),
                        new DemoItem("Spicy Mayo Dip", "Creamy Kewpie mayo mixed with Japanese togarashi and sriracha", 35.0, true, false, "Sides")
                )
        ));

        // 10. Momos and Tibetan
        list.add(new DemoRestaurant(
                "The Momo Trail",
                "Authentic Himalayan momos, hearty thukpa soups, and Tibetan street favorites.",
                "Momos and Tibetan",
                "Tibetan momos, thukpa noodle soups, and Himalayan street comfort food",
                "Majnu Ka Tilla, Delhi",
                28.7041, 77.2272, 4.8, 2800, 20, 30, 25.0, "₹",
                true, "Free Thukpa on orders above ₹349",
                "https://images.unsplash.com/photo-1625398407796-82650a8c135f?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Steamed Chicken Momos (8 pcs)", "Classic thin-skinned dumplings stuffed with juicy minced chicken and coriander", 139.0, false, true, "Steamed Momos"),
                        new DemoItem("Steamed Veg Darjeeling Momos (8 pcs)", "Delicate dumplings filled with minced cabbage, carrots, onion and garlic", 109.0, true, true, "Steamed Momos"),
                        new DemoItem("Steamed Paneer Tikka Momos (8 pcs)", "Soft momos packed with spiced cottage cheese and spring onions", 129.0, true, false, "Steamed Momos"),
                        new DemoItem("Pan-Fried Kothey Chicken Momos (8 pcs)", "Pan seared dumplings with crunchy golden bottom and tender juicy top", 159.0, false, true, "Fried Momos"),
                        new DemoItem("Crispy Fried Chicken Momos (8 pcs)", "Deep fried crunchy momos served with fiery red garlic chilli chutney", 149.0, false, false, "Fried Momos"),
                        new DemoItem("Fiery Jhol Chicken Momos (8 pcs)", "Momos drowned in a bowl of hot, tangy roasted sesame and tomato broth", 169.0, false, true, "Jhol Momos"),
                        new DemoItem("Jhol Veg Momos (8 pcs)", "Steamed veg dumplings served in aromatic spicy Nepali sesame gravy", 139.0, true, false, "Jhol Momos"),
                        new DemoItem("Afghani Creamy Chicken Momos (8 pcs)", "Fried momos tossed in rich cashew, cream, and charred capsicum marinade", 179.0, false, true, "Tandoori & Afghani"),
                        new DemoItem("Tandoori Chicken Momos (8 pcs)", "Skewered momos marinated in red tandoori masala and baked over charcoal", 179.0, false, true, "Tandoori & Afghani"),
                        new DemoItem("Tandoori Paneer Momos (8 pcs)", "Charcoal grilled paneer momos dusted with chaat masala", 159.0, true, false, "Tandoori & Afghani"),
                        new DemoItem("Kurkure Crunchy Chicken Momos (8 pcs)", "Momos coated in crispy cornflakes batter and deep fried to supreme crunch", 169.0, false, true, "Specialty Momos"),
                        new DemoItem("Kurkure Veg Momos (8 pcs)", "Crispy cornflake crusted vegetarian momos served with mayo dip", 139.0, true, false, "Specialty Momos"),
                        new DemoItem("Chicken Thukpa", "Hearty Tibetan clear chicken broth with noodles, shredded chicken and greens", 189.0, false, true, "Tibetan Mains"),
                        new DemoItem("Veg Thukpa", "Comforting vegetable noodle soup seasoned with ginger, garlic and Himalayan herbs", 159.0, true, false, "Tibetan Mains"),
                        new DemoItem("Chicken Thenthuk", "Traditional hand-pulled flat pasta squares in warming bone broth", 199.0, false, false, "Tibetan Mains"),
                        new DemoItem("Veg Thenthuk", "Hand-torn noodle soup with fresh mushrooms, spinach and radish", 169.0, true, false, "Tibetan Mains"),
                        new DemoItem("Shaphaley (2 pcs)", "Tibetan deep fried bread pocket filled with seasoned minced chicken", 129.0, false, true, "Street Bites"),
                        new DemoItem("Veg Shaphaley (2 pcs)", "Crispy golden pastry pockets stuffed with seasoned spiced vegetables", 99.0, true, false, "Street Bites"),
                        new DemoItem("Tibetan Butter Tea (Po Cha)", "Traditional churned tea brewed with black tea leaves, yak butter, and salt", 59.0, true, false, "Beverages"),
                        new DemoItem("Tingmo Steamed Bread (2 pcs)", "Soft flower-shaped steamed Tibetan yeast bread", 59.0, true, false, "Breads"),
                        new DemoItem("Tingmo with Chicken Shapta", "Steamed bread served with spicy sliced chicken stir-fry gravy", 249.0, false, true, "Tibetan Mains"),
                        new DemoItem("Tingmo with Veg Shapta", "Steamed bread served with spicy dry-tossed garden vegetables", 199.0, true, false, "Tibetan Mains"),
                        new DemoItem("Crispy Chilli Momo Burger", "Pan fried momo patty sandwiched in soft burger bun with spicy schezwan sauce", 119.0, true, false, "Street Bites"),
                        new DemoItem("Spicy Dry Buff/Chicken Chili", "Crispy shredded chicken tossed with onions, green chillies and dark soya", 249.0, false, false, "Street Bites"),
                        new DemoItem("Wai Wai Sadheko", "Crunchy Himalayan dry instant noodle salad tossed with onion, tomato and lime", 89.0, true, false, "Street Bites"),
                        new DemoItem("Tibetan Sweet Rice (Dresi)", "Steamed sweet basmati rice tossed with butter, raisins and brown sugar", 89.0, true, false, "Desserts"),
                        new DemoItem("Extra Fiery Red Chili Dip", "Hot roasted red chilli, garlic and tomato dip", 20.0, true, false, "Sides"),
                        new DemoItem("Sesame Peanut Dip", "Creamy ground roasted sesame and peanut dip", 25.0, true, false, "Sides")
                )
        ));

        // 11. Rolls and Wraps
        list.add(new DemoRestaurant(
                "Rolls Royce Kathi Co.",
                "Kolkata street-style layered laccha paratha kathi rolls and loaded tortilla wraps.",
                "Rolls and Wraps",
                "Crispy kathi rolls, egg frankies, and loaded shawarma wraps",
                "Gariahat, Kolkata",
                22.5186, 88.3644, 4.7, 3400, 15, 25, 20.0, "₹",
                true, "Roll Combo: 2 Rolls + Drink at ₹249",
                "https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Double Chicken Double Egg Kathi Roll", "Two fried eggs on laccha paratha loaded with grilled chicken, sliced onions, and lime", 179.0, false, true, "Signature Rolls"),
                        new DemoItem("Classic Kolkata Chicken Roll", "Flaky paratha layered with spicy grilled chicken tikka and tangy green chutney", 129.0, false, true, "Signature Rolls"),
                        new DemoItem("Mutton Boti Kebab Roll", "Tender spiced mutton cubes wrapped with crunchy onions and lemon juice", 219.0, false, true, "Mutton Rolls"),
                        new DemoItem("Paneer Tikka Mayo Roll", "Chargrilled cottage cheese chunks tossed with bell peppers and tandoori mayo", 139.0, true, true, "Veg Rolls"),
                        new DemoItem("Double Egg Kathi Roll", "Crispy paratha coated with two fluffy eggs, chaat masala and sliced green chillies", 99.0, false, true, "Egg Rolls"),
                        new DemoItem("Cheesy Corn & Jalapeno Wrap", "Golden sweet corn and pickled jalapeños smothered in molten cheese spread", 129.0, true, false, "Veg Rolls"),
                        new DemoItem("Soya Chaap Malai Roll", "Tender soya chaap tossed in creamy cashew cream rolled in butter paratha", 139.0, true, false, "Veg Rolls"),
                        new DemoItem("Spicy Schezwan Chicken Wrap", "Diced chicken tossed in fiery schezwan sauce rolled with crunchy iceberg lettuce", 149.0, false, false, "Specialty Wraps"),
                        new DemoItem("Butter Chicken Loaded Roll", "Rich shredded butter chicken gravy wrapped in flaky paratha with mint sauce", 169.0, false, true, "Signature Rolls"),
                        new DemoItem("Crispy Falafel Shawarma Wrap", "Herb chickpea falafels with tahini garlic sauce, pickled turnips and hummus", 139.0, true, true, "Shawarma"),
                        new DemoItem("Lebanese Chicken Shawarma Roll", "Slow roasted rotisserie spiced chicken strips with garlic toum in pita bread", 169.0, false, true, "Shawarma"),
                        new DemoItem("BBQ Smoked Chicken Wrap", "Pulled smoked chicken tossed in hickory BBQ sauce with melted cheddar", 159.0, false, false, "Specialty Wraps"),
                        new DemoItem("Aloo Cheese Frankie", "Spiced mashed potato roll topped with cheese and secret frankie masala", 89.0, true, false, "Frankies"),
                        new DemoItem("Mushroom Masala Frankie", "Sautéed button mushrooms in spicy onion gravy wrapped with crunchy onions", 119.0, true, false, "Frankies"),
                        new DemoItem("Paneer Makhani Frankie", "Cottage cheese cubes bathed in rich tomato makhani gravy", 129.0, true, false, "Frankies"),
                        new DemoItem("Crispy Fish Fry Roll", "Crumb fried fish fillet with tartar sauce wrapped in flaky paratha", 199.0, false, false, "Specialty Wraps"),
                        new DemoItem("Egg Cheese Burst Roll", "Fluffy double egg paratha filled with melted mozzarella and green chillies", 119.0, false, false, "Egg Rolls"),
                        new DemoItem("Double Mutton Keema Roll", "Spiced minced mutton cooked with peas and wrapped in warm paratha", 239.0, false, true, "Mutton Rolls"),
                        new DemoItem("Whole Wheat Chicken Tikka Roll", "Healthy 100% whole wheat roti filled with roasted chicken and fresh salad", 149.0, false, false, "Healthy Wraps"),
                        new DemoItem("Whole Wheat Paneer Roll", "Whole wheat roti with low-oil grilled paneer and mint curd", 139.0, true, false, "Healthy Wraps"),
                        new DemoItem("Crispy French Fries", "Golden salted potato fries", 79.0, true, false, "Sides"),
                        new DemoItem("Cheesy Jalapeno Dip", "Creamy cheese dip with spicy jalapeño bits", 25.0, true, false, "Sides"),
                        new DemoItem("Mint Chutney Cup", "Fresh coriander mint green dip", 15.0, true, false, "Sides"),
                        new DemoItem("Extra Laccha Paratha", "Layered whole wheat flatbread cooked on tawa", 35.0, true, false, "Sides"),
                        new DemoItem("Gulab Jamun (1 pc)", "Warm sweet khoya dumpling in syrup", 30.0, true, false, "Desserts"),
                        new DemoItem("Mango Frooti Pet Bottle", "Sweet mango fruit drink 250ml", 25.0, true, false, "Beverages"),
                        new DemoItem("Thums Up Can 300ml", "Spicy carbonated cola beverage", 40.0, true, false, "Beverages"),
                        new DemoItem("Sweet Lemonade", "Chilled lemonade with sugar and salt", 49.0, true, false, "Beverages")
                )
        ));

        // 12. Street Food and Chaat
        list.add(new DemoRestaurant(
                "Purani Dilli Chaat Corner",
                "Legendary Old Delhi street chaats, tangy golgappas, and sizzling butter pav bhaji.",
                "Street Food and Chaat",
                "Crispy street chaat, pani puri, pav bhaji, and roadside snacks",
                "Chandni Chowk, Old Delhi",
                28.6506, 77.2303, 4.9, 4100, 15, 25, 20.0, "₹",
                true, "Buy Any 3 Chaats, Get 1 Free Drink",
                "https://images.unsplash.com/photo-1601050690597-df0568f70950?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Dahi Ke Sholay (4 pcs)", "Crispy bread pockets stuffed with spiced hung curd, bell peppers, and fresh coriander", 119.0, true, true, "Specialties"),
                        new DemoItem("Classic Golgappe / Pani Puri (6 pcs)", "Crispy semolina puris with potato-chickpea filling and mint spicy + sweet tamarind waters", 59.0, true, true, "Pani Puri"),
                        new DemoItem("Dahi Puri with Sweet Curd (6 pcs)", "Crisp puris filled with potatoes and loaded with sweetened yogurt, sev and chutneys", 79.0, true, true, "Pani Puri"),
                        new DemoItem("Sev Puri Papdi", "Flat crispy papdis topped with spiced potatoes, onions, trio of chutneys and mountain of sev", 69.0, true, true, "Chaats"),
                        new DemoItem("Dahi Bhalla Chaat with Saunth", "Soft lentil dumplings soaked in creamy sweetened yogurt topped with pomegranate and cumin", 89.0, true, true, "Chaats"),
                        new DemoItem("Raj Kachori Royal", "Giant crispy kachori filled with sprouts, bhallas, potatoes, yogurt and dried nuts", 119.0, true, true, "Specialties"),
                        new DemoItem("Delhi Crispy Aloo Tikki", "Shallow fried crisp potato cutlet served with chole gravy, curd, and zesty chutneys", 79.0, true, true, "Tikkis"),
                        new DemoItem("Stuffed Paneer Aloo Tikki", "Crispy potato patty stuffed with spiced cottage cheese and peas", 99.0, true, false, "Tikkis"),
                        new DemoItem("Papdi Chaat with Mint & Tamarind", "Crisp flour wafers layered with boiled potatoes, chickpeas, curd and spicy mint chutney", 79.0, true, false, "Chaats"),
                        new DemoItem("Samosa Chaat with Chole (2 pcs)", "Crushed hot potato samosas drenched in spicy chickpea gravy and sweet curd", 89.0, true, true, "Chaats"),
                        new DemoItem("Kachori with Hing Aloo Sabzi (2 pcs)", "Flaky fried kachoris served with spicy asafoetida tempered potato curry", 79.0, true, false, "Snacks"),
                        new DemoItem("Pav Bhaji Amul Butter", "Mashed spiced vegetable mash cooked on giant tawa with lavish Amul butter, served with 2 pavs", 129.0, true, true, "Pav Bhaji"),
                        new DemoItem("Extra Butter Pav (Pair)", "Pair of soft pav buns toasted with generous butter", 39.0, true, false, "Pav Bhaji"),
                        new DemoItem("Cheese Pav Bhaji", "Spiced vegetable bhaji topped with shredded processed cheddar cheese", 159.0, true, false, "Pav Bhaji"),
                        new DemoItem("Vada Pav Mumbai Style (2 pcs)", "Spicy potato batata vada in pav with fiery garlic peanut chutney and fried green chilli", 69.0, true, true, "Snacks"),
                        new DemoItem("Dabeli with Pomegranate & Sev (2 pcs)", "Spiced potato mash burger stuffed with peanuts, sev, and sweet tamarind sauce", 69.0, true, false, "Snacks"),
                        new DemoItem("Bedmi Puri with Aloo Sabzi (4 pcs)", "Crisp urad dal stuffed puris served with spicy methi flavored potato curry", 109.0, true, false, "Snacks"),
                        new DemoItem("Matar Kulcha Old Delhi Style", "White peas cooked in tangy spices served with 2 soft tandoori kulchas", 89.0, true, false, "Snacks"),
                        new DemoItem("Bhel Puri with Crispy Farsan", "Puffed rice tossed with onions, tomatoes, raw mango, sev and tangy chutney", 59.0, true, false, "Chaats"),
                        new DemoItem("Corn Cheese Chaat", "Sweet boiled corn kernels tossed with butter, cheese and chaat spices", 79.0, true, false, "Chaats"),
                        new DemoItem("Ram Ladoo with Radish & Chutney", "Hot and fluffy yellow moong dal fritters topped with grated mooli and green chutney", 69.0, true, true, "Snacks"),
                        new DemoItem("Masala Chana Chaat", "Boiled black chickpeas tossed with onions, tomatoes, green chillies and lemon juice", 59.0, true, false, "Chaats"),
                        new DemoItem("Shikkanji Spiced Lemonade", "Old Delhi style chilled lemonade with roasted cumin, mint, and black salt", 49.0, true, true, "Beverages"),
                        new DemoItem("Kulhad Masala Chai", "Strong ginger and green cardamom brewed tea served in an earthen clay cup", 39.0, true, false, "Beverages"),
                        new DemoItem("Badam Kesar Milk (Cold)", "Chilled thick milk enriched with crushed almonds, saffron and cardamom", 69.0, true, false, "Beverages"),
                        new DemoItem("Rabdi Falooda Kulfi", "Dense kesar kulfi served with sweet rabdi, corn starch vermicelli and rose syrup", 99.0, true, true, "Desserts"),
                        new DemoItem("Kesar Malai Kulfi on Stick", "Traditional slow cooked clotted milk ice cream on wooden stick", 59.0, true, false, "Desserts"),
                        new DemoItem("Extra Teekha Pani / Meetha Pani", "Bottle of signature spicy mint or sweet date tamarind golgappa water", 20.0, true, false, "Sides")
                )
        ));

        // 13. Dhaba and Thali
        list.add(new DemoRestaurant(
                "Sher-E-Punjab Dhaba & Thali",
                "Highway-style wholesome thalis, desi ghee dal tadka, and hearty village combos.",
                "Dhaba and Thali",
                "Traditional complete thalis, dhabas specialties, and homestyle gravies",
                "Murthal Highway, Haryana",
                28.9845, 77.0712, 4.8, 2900, 25, 35, 30.0, "₹₹",
                true, "Grand Royal Thali at special ₹299",
                "https://images.unsplash.com/photo-1546833999-b9f581a1996d?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Maharaja Non-Veg Thali", "Kadhai chicken, mutton curry, dal makhani, jeera rice, 2 laccha parathas, raita, gulab jamun", 349.0, false, true, "Thalis"),
                        new DemoItem("Shahi Punjabi Veg Thali", "Paneer butter masala, dal makhani, aloo gobhi, jeera rice, 2 butter rotis, boondi raita, sweet", 269.0, true, true, "Thalis"),
                        new DemoItem("Executive Meal Box", "Dal makhani, shahi paneer, basmati rice, 2 tandoori rotis, salad and pickle", 199.0, true, true, "Thalis"),
                        new DemoItem("Chole Chawal Highway Thali", "Pindi chole with steamed basmati rice, 1 tandoori roti, onions and green chilli", 149.0, true, false, "Combos"),
                        new DemoItem("Rajma Chawal Dhaba Bowl", "Slow cooked Jammu rajma over fragrant basmati rice topped with pure ghee", 149.0, true, true, "Combos"),
                        new DemoItem("Kadhi Pakora Rice Bowl", "Sour Punjabi curd kadhi with crispy pakoras served over basmati rice", 149.0, true, false, "Combos"),
                        new DemoItem("Dal Tadka Desi Ghee", "Yellow lentils cooked with garlic, onions and cumin fried in pure cow ghee", 169.0, true, true, "Mains"),
                        new DemoItem("Dal Makhani Dhaba Special", "Overnight cooked black lentils rich in butter and slow charcoal smoke", 219.0, true, true, "Mains"),
                        new DemoItem("Paneer Butter Masala", "Soft paneer cubes in velvety tomato cashew gravy with fenugreek leaves", 249.0, true, true, "Mains"),
                        new DemoItem("Kadhai Chicken Dhaba Cut", "Bone-in chicken pieces braised in spicy coriander tomato masala with bell peppers", 299.0, false, true, "Mains"),
                        new DemoItem("Mutton Curry Desi Style", "Tender goat meat slow cooked with whole spices, ginger, and caramelized onions", 369.0, false, true, "Mains"),
                        new DemoItem("Egg Curry Double", "Two hard-boiled eggs in robust homestyle onion and tomato gravy", 179.0, false, false, "Mains"),
                        new DemoItem("Aloo Gobhi Adraki", "Dry preparation of potatoes and cauliflower tossed with fresh ginger strips", 159.0, true, false, "Mains"),
                        new DemoItem("Baingan Bharta Smoked", "Charcoal roasted mashed eggplant cooked with green peas, onions and tomatoes", 169.0, true, false, "Mains"),
                        new DemoItem("Bhindi Do Pyaza", "Fresh tender okra tossed with double the quantity of caramelized onions", 159.0, true, false, "Mains"),
                        new DemoItem("Jeera Rice Ghee Roasted", "Steamed basmati rice tempered with cumin seeds and pure ghee", 119.0, true, false, "Rice"),
                        new DemoItem("Steamed Basmati Rice", "Aged long grain aromatic rice cooked to perfection", 99.0, true, false, "Rice"),
                        new DemoItem("Tandoori Roti with Butter", "Clay oven roasted wheat bread topped with creamy butter", 20.0, true, false, "Breads"),
                        new DemoItem("Plain Tandoori Roti", "Oil-free crisp wheat bread from tandoor", 15.0, true, false, "Breads"),
                        new DemoItem("Missi Roti", "Gram flour and whole wheat flatbread spiced with ajwain and onions", 35.0, true, false, "Breads"),
                        new DemoItem("Lachha Paratha Makhan Maar Ke", "Multi-layered crispy paratha slathered with homemade white butter", 45.0, true, false, "Breads"),
                        new DemoItem("White Butter (Makkhan Scoop)", "Fresh churned unsalted white dairy butter", 25.0, true, false, "Sides"),
                        new DemoItem("Boondi Raita Tub", "Crisp boondi in chilled seasoned yogurt", 49.0, true, false, "Sides"),
                        new DemoItem("Green Salad Bowl", "Sliced cucumbers, tomatoes, carrots and onions with lemon wedge", 40.0, true, false, "Sides"),
                        new DemoItem("Sirka Onions Extra", "Baby shallots soaked in vinegar brine", 15.0, true, false, "Sides"),
                        new DemoItem("Gulab Jamun (2 pcs)", "Warm milk solid balls soaked in fragrant sugar syrup", 60.0, true, false, "Desserts"),
                        new DemoItem("Sweet Lassi in Kulhad", "Rich churned yogurt drink topped with clotted cream in terracotta cup", 59.0, true, true, "Beverages"),
                        new DemoItem("Salted Jeera Chhachh", "Spiced refreshing buttermilk with mint and roasted cumin", 39.0, true, false, "Beverages")
                )
        ));

        // 14. Kebab and Grill
        list.add(new DemoRestaurant(
                "The Charcoal Kebab Co.",
                "Awadhi and Afghani style charcoal grilled kebabs, tikkas, and tawa flatbreads.",
                "Kebab and Grill",
                "Charcoal grilled seekh kebabs, malai tikkas, and tawa breads",
                "Hazratganj, Lucknow",
                26.8500, 80.9499, 4.9, 2150, 30, 40, 35.0, "₹₹₹",
                true, "Kebab Platter: 4 Assorted Kebabs at ₹499",
                "https://images.unsplash.com/photo-1544025162-d76694265947?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Galouti Kebab Melt-in-Mouth (4 pcs)", "Traditional Lucknowi minced lamb patties with 160 secret spices and saffron", 289.0, false, true, "Signature Kebabs"),
                        new DemoItem("Chicken Seekh Kebab (4 pcs)", "Minced chicken skewers seasoned with mint, green chillies and roasted spices", 249.0, false, true, "Seekh Kebabs"),
                        new DemoItem("Mutton Seekh Kebab (4 pcs)", "Spiced minced goat meat skewers grilled over glowing coal embers", 319.0, false, true, "Seekh Kebabs"),
                        new DemoItem("Murgh Tangdi Kebab (2 pcs)", "Chicken drumsticks stuffed with spiced cheese and char-grilled", 239.0, false, false, "Tandoori Tikkas"),
                        new DemoItem("Murgh Malai Tikka (6 pcs)", "Boneless chicken marinated in cream, cheese, cardamom, and white pepper", 279.0, false, true, "Tandoori Tikkas"),
                        new DemoItem("Tandoori Boti Kebab", "Tender boneless mutton cubes roasted with dry coriander and red chilli rub", 319.0, false, false, "Signature Kebabs"),
                        new DemoItem("Kakori Kebab Lucknowi (4 pcs)", "The softest seekh kebab in the world, crafted with raw papaya and clarified butter", 339.0, false, true, "Signature Kebabs"),
                        new DemoItem("Dahi Ke Kebab (4 pcs)", "Crispy outer crust filled with creamy hung curd, paneer and spices", 199.0, true, true, "Veg Kebabs"),
                        new DemoItem("Paneer Tikka Shashlik (6 pcs)", "Marinated paneer skewers with bell peppers and onions baked in tandoor", 239.0, true, true, "Veg Kebabs"),
                        new DemoItem("Tandoori Mushroom Tikka", "Button mushrooms stuffed with spiced cheese and roasted over coals", 219.0, true, false, "Veg Kebabs"),
                        new DemoItem("Soya Malai Chaap Tikka", "Charred soya chaap tossed in cream, lemon and chaat masala", 199.0, true, false, "Veg Kebabs"),
                        new DemoItem("Fish Tikka Ajwaini (5 pcs)", "Boneless fish chunks marinated in carom seeds, mustard oil and lemon juice", 349.0, false, true, "Seafood Kebabs"),
                        new DemoItem("Tandoori Jhinga (Prawns 6 pcs)", "Jumbo tiger prawns marinated in saffron tandoori spices and char-grilled", 429.0, false, false, "Seafood Kebabs"),
                        new DemoItem("Pahadi Chicken Tikka", "Chicken cubes coated with coriander, mint and mountain green herb paste", 269.0, false, false, "Tandoori Tikkas"),
                        new DemoItem("Chicken Hariyali Kebab", "Tender chicken marinated in spinach, fresh mint and green chilli paste", 259.0, false, false, "Tandoori Tikkas"),
                        new DemoItem("Reshmi Kebab Creamy", "Egg white and almond paste marinated silken chicken skewers", 279.0, false, false, "Tandoori Tikkas"),
                        new DemoItem("Ulte Tawe Ka Paratha", "Silky soft Mughlai paratha cooked over inverted griddle with pure ghee", 45.0, true, true, "Breads"),
                        new DemoItem("Sheermal Saffron Sweet Bread", "Traditional Awadhi saffron flavored sweet leavened baked bread", 55.0, true, true, "Breads"),
                        new DemoItem("Rumali Roti", "Ultra-thin bread tossed in the air and baked on dome", 35.0, true, false, "Breads"),
                        new DemoItem("Mughlai Keema Pav", "Slow cooked minced mutton curry served with butter toasted pavs", 189.0, false, true, "Street Bites"),
                        new DemoItem("Kebab Platter Veg (8 pcs)", "Assortment of paneer tikka, dahi kebab, mushroom tikka and soya chaap", 399.0, true, true, "Platters"),
                        new DemoItem("Kebab Platter Non-Veg (8 pcs)", "Assortment of chicken seekh, malai tikka, mutton seekh and fish tikka", 499.0, false, true, "Platters"),
                        new DemoItem("Mint Coriander Chutney", "Zesty green dipping sauce made with fresh herbs and lemon", 20.0, true, false, "Sides"),
                        new DemoItem("Laccha Onion Salad", "Sliced red onion rings dusted with degi mirch and lemon juice", 25.0, true, false, "Sides"),
                        new DemoItem("Shahi Tukda with Rabdi", "Deep fried bread pudding bathed in condensed milk and cardamom", 89.0, true, true, "Desserts"),
                        new DemoItem("Kulfi Falooda Royal", "Clotted cream kulfi served with rose syrup, sweet noodles and sabja seeds", 99.0, true, false, "Desserts"),
                        new DemoItem("Zafrani Phirni", "Chilled Kashmiri rice pudding topped with silver vark and almonds", 79.0, true, false, "Desserts"),
                        new DemoItem("Rooh Afza Sharbat", "Classic cooling rose and herbal syrup served with chilled water and lemon", 49.0, true, false, "Beverages")
                )
        ));

        // 15. Café and Sandwiches
        list.add(new DemoRestaurant(
                "Roast & Beans Artisan Café",
                "Freshly brewed specialty coffees, gourmet grilled sourdough sandwiches, and brunch bowls.",
                "Café and Sandwiches",
                "Specialty espresso, artisanal grilled paninis, and healthy toasts",
                "Jubilee Hills, Hyderabad",
                17.4319, 78.4073, 4.8, 1600, 20, 30, 30.0, "₹₹",
                true, "Free Cookie with any Large Coffee",
                "https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Grilled Pesto Chicken Focaccia", "Herbed grilled chicken breast, house basil pesto, sundried tomatoes on focaccia", 249.0, false, true, "Sandwiches"),
                        new DemoItem("Smoked Paneer Tikka Sourdough", "Charcoal smoked paneer, bell pepper relish and mint mayo on toasted sourdough", 219.0, true, true, "Sandwiches"),
                        new DemoItem("Classic Club Sandwich Triple Decker", "Layered chicken ham, fried egg, cheddar, lettuce and tomato on toasted bread", 239.0, false, true, "Sandwiches"),
                        new DemoItem("Avocado & Poached Egg Toast", "Mashed Hass avocado on toasted artisan sourdough topped with two soft eggs", 269.0, false, true, "Toasts"),
                        new DemoItem("Truffle Mushroom & Cheese Croissant", "Flaky French butter croissant stuffed with creamed mushrooms and gruyere", 229.0, true, true, "Croissants"),
                        new DemoItem("Spinach Corn Grilled Sandwich", "Creamy sweet corn and tender spinach with melted mozzarella cheese", 169.0, true, false, "Sandwiches"),
                        new DemoItem("Bombay Masala Toastie", "Street style spiced potato sandwich toasted with mint chutney and sev", 149.0, true, false, "Sandwiches"),
                        new DemoItem("Crispy B.L.T. Bacon Sandwich", "Smoked crispy bacon strips, crisp lettuce, sliced tomato and herb mayo", 259.0, false, false, "Sandwiches"),
                        new DemoItem("Roast Turkey Breast Panini", "Sliced roast turkey, cranberry compote and melted brie on crusty panini", 279.0, false, false, "Sandwiches"),
                        new DemoItem("Mediterranean Veg Wrap with Hummus", "Falafel, cucumbers, tomatoes, feta and smooth hummus in tortilla wrap", 199.0, true, false, "Wraps"),
                        new DemoItem("Artisanal Cappuccino", "Double shot of single origin Arabica espresso with microfoam steamed milk", 149.0, true, true, "Coffee"),
                        new DemoItem("Vanilla Latte (Hot/Iced)", "Velvety steamed milk with double espresso and Madagascar vanilla syrup", 169.0, true, true, "Coffee"),
                        new DemoItem("Spanish Iced Latte with Condensed Milk", "Rich espresso poured over sweet condensed milk, ice cubes and cold milk", 189.0, true, true, "Coffee"),
                        new DemoItem("Classic Americano", "Double shot of espresso diluted with hot water for clean bold cup", 119.0, true, false, "Coffee"),
                        new DemoItem("Cold Brew Tonic", "18-hour steeped cold brew poured over sparkling tonic water with orange peel", 179.0, true, false, "Coffee"),
                        new DemoItem("Vietnamese Iced Coffee", "Dark drip-brewed robusta coffee with sweetened condensed milk over ice", 169.0, true, false, "Coffee"),
                        new DemoItem("Caramel Macchiato", "Layered steamed milk with espresso and rich butter caramel drizzle", 179.0, true, false, "Coffee"),
                        new DemoItem("Belgian Hot Chocolate", "Melted dark Belgian chocolate whisked with hot creamy milk and marshmallows", 189.0, true, true, "Beverages"),
                        new DemoItem("Matcha Green Tea Latte", "Japanese stone ground matcha whisked with oat milk and honey", 199.0, true, false, "Beverages"),
                        new DemoItem("English Breakfast Tea", "Robust traditional black tea brewed and served with warm milk and lemon", 99.0, true, false, "Tea"),
                        new DemoItem("Peach Passion Iced Tea", "Brewed black tea infused with sweet peach syrup and mint leaves", 139.0, true, false, "Beverages"),
                        new DemoItem("Lemon Mint Cold Brew", "Refreshing cold brew coffee infused with fresh citrus and mint", 159.0, true, false, "Coffee"),
                        new DemoItem("Blueberry Muffin", "Moist bakery muffin bursting with fresh blueberries and crumb topping", 99.0, true, false, "Bakery"),
                        new DemoItem("Almond Biscotti (2 pcs)", "Twice-baked Italian crunchy cookies studded with roasted whole almonds", 69.0, true, false, "Bakery"),
                        new DemoItem("Banana Walnut Bread Slice", "Warm spiced banana cake slice with crunchy toasted walnuts", 89.0, true, true, "Bakery"),
                        new DemoItem("Giant Choco Chip Cookie", "Chewy buttery cookie packed with dark chocolate chunks", 79.0, true, true, "Bakery"),
                        new DemoItem("Butter Croissant French", "Flaky layered all-butter croissant baked fresh daily", 119.0, true, false, "Bakery"),
                        new DemoItem("Oat / Almond Milk Shot", "Dairy-free plant based milk upgrade", 40.0, true, false, "Add-ons")
                )
        ));

        // 16. Bakery
        list.add(new DemoRestaurant(
                "The French Crumb Bakery",
                "European artisan breads, buttery croissants, delicate macarons, and decadent cakes.",
                "Bakery",
                "Freshly baked sourdough, French viennoiserie, gourmet pastries, and cakes",
                "Vasant Vihar, New Delhi",
                28.5603, 77.1620, 4.9, 1780, 20, 30, 30.0, "₹₹",
                true, "Bakery Box: 3 Pastries at ₹299",
                "https://images.unsplash.com/photo-1509440159596-0249088772ff?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Butter Croissant Authentic", "Classic crescent-shaped French pastry with honeycomb flaky crumb", 119.0, true, true, "Viennoiserie"),
                        new DemoItem("Pain au Chocolat", "Flaky golden puff pastry rolled around two bars of rich dark chocolate", 139.0, true, true, "Viennoiserie"),
                        new DemoItem("Almond Frangipane Croissant", "Croissant filled with rich almond frangipane cream and toasted sliced almonds", 169.0, true, true, "Viennoiserie"),
                        new DemoItem("Sourdough Country Loaf 400g", "Naturally leavened crusty artisan bread with chewy crumb and pleasant tang", 149.0, true, true, "Breads"),
                        new DemoItem("Multigrain Sandwich Bread Loaf", "Soft sliced loaf enriched with flax seeds, sunflower seeds, and rolled oats", 79.0, true, false, "Breads"),
                        new DemoItem("Brioche Burger Buns (Pack of 4)", "Golden, glossy, buttery buns ideal for gourmet home burgers", 99.0, true, false, "Breads"),
                        new DemoItem("Garlic Herb Focaccia", "Italian dimpled flatbread infused with rosemary, garlic and extra virgin olive oil", 129.0, true, false, "Breads"),
                        new DemoItem("Baguette Parisienne", "Traditional crusty French white bread stick with airy crumb", 89.0, true, false, "Breads"),
                        new DemoItem("Blueberry Cheesecake Slice", "Creamy baked New York cheesecake topped with sweet wild blueberry compote", 179.0, true, true, "Cakes & Tarts"),
                        new DemoItem("New York Baked Cheesecake Slice", "Dense and velvety classic cream cheese cake with buttery graham crust", 189.0, true, true, "Cakes & Tarts"),
                        new DemoItem("Belgian Dark Chocolate Cake Slice", "Decadent multi-layered sponge with 70% dark Belgian chocolate ganache", 169.0, true, true, "Cakes & Tarts"),
                        new DemoItem("Opera Cake French Classic", "Almond sponge soaked in coffee syrup, layered with ganache and coffee buttercream", 199.0, true, false, "Cakes & Tarts"),
                        new DemoItem("Red Velvet Cream Cheese Slice", "Ruby cocoa sponge layered with tangy whipped cream cheese frosting", 149.0, true, false, "Cakes & Tarts"),
                        new DemoItem("Lemon Meringue Tart", "Crisp buttery pastry shell filled with zesty lemon curd and torched meringue", 139.0, true, false, "Cakes & Tarts"),
                        new DemoItem("Salted Caramel Macaron (Box of 4)", "Delicate almond meringue cookies with fleur de sel caramel filling", 199.0, true, true, "Desserts"),
                        new DemoItem("Cinnamon Swirl Roll", "Fluffy yeast roll packed with Ceylon cinnamon sugar and cream cheese icing", 129.0, true, true, "Pastries"),
                        new DemoItem("Apple Crumble Danish", "Puff pastry square topped with spiced caramelized apples and crunchy crumble", 139.0, true, false, "Pastries"),
                        new DemoItem("Chocolate Eclair with Custard", "Choux pastry filled with vanilla bean cream and dipped in dark chocolate glaze", 129.0, true, false, "Pastries"),
                        new DemoItem("Fudge Walnut Brownie", "Dense dark chocolate brownie packed with toasted walnut chunks", 99.0, true, true, "Desserts"),
                        new DemoItem("Savory Chicken Puff Pastry", "Flaky puff pastry turnover filled with spicy minced chicken", 79.0, false, true, "Savory Bakes"),
                        new DemoItem("Paneer Bhurji Stuffed Puff", "Buttery pastry stuffed with spiced cottage cheese scramble", 69.0, true, false, "Savory Bakes"),
                        new DemoItem("Mushroom Cheese Tart", "Shortcrust tart filled with sautéed portobello mushrooms and melted gruyere", 119.0, true, false, "Savory Bakes"),
                        new DemoItem("Banana Walnut Loaf Slice", "Moist loaf cake prepared with ripe bananas and roasted walnuts", 89.0, true, false, "Teacakes"),
                        new DemoItem("Strawberry Tartlet", "Fresh local strawberries layered over vanilla pastry cream in crisp shell", 149.0, true, false, "Cakes & Tarts"),
                        new DemoItem("Sourdough Crackers Box", "Crispy snack crackers baked with olive oil, sea salt and cracked pepper", 99.0, true, false, "Breads"),
                        new DemoItem("Herb Butter Tub 100g", "Whipped dairy butter infused with garlic, parsley and sea salt", 79.0, true, false, "Sides"),
                        new DemoItem("Extra Cream Cheese Dip", "Whipped plain cream cheese spread", 40.0, true, false, "Sides"),
                        new DemoItem("Assorted Cookies Box 200g", "Box of handmade butter, chocolate chip, and oatmeal cranberry cookies", 189.0, true, false, "Gifts")
                )
        ));

        // 17. Desserts and Ice Cream
        list.add(new DemoRestaurant(
                "Sweet Swirls & Gelateria",
                "Authentic Italian artisan gelatos, warm waffles, molten lava sundaes, and puddings.",
                "Desserts and Ice Cream",
                "Italian gelato, Belgian waffles, lava cakes, and indulgent sundaes",
                "Koregaon Park, Pune",
                18.5362, 73.8940, 4.8, 2200, 15, 25, 25.0, "₹₹",
                true, "Buy 2 Scoops Get 1 Free on Weekdays",
                "https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Belgian Dark Chocolate Gelato 500ml", "Intense 70% Belgian cocoa slow churned gelato tub", 349.0, true, true, "Gelato Tubs"),
                        new DemoItem("Sicilian Pistachio Gelato 500ml", "Roasted green Bronte pistachio churned gelato tub with nutty richness", 399.0, true, true, "Gelato Tubs"),
                        new DemoItem("Madagascar Vanilla Bean Gelato (Scoop)", "Classic gelato speckled with real vanilla bean pods", 99.0, true, false, "Scoops"),
                        new DemoItem("Alphonso Mango Sorbet (Vegan)", "Dairy-free refreshing fruit sorbet made from Ratnagiri Alphonso mangoes", 119.0, true, true, "Scoops"),
                        new DemoItem("Salted Caramel Crunch Gelato (Scoop)", "Caramel gelato ribboned with fleur de sel and caramelized butter crisps", 119.0, true, true, "Scoops"),
                        new DemoItem("Ferrero Rocher Gelato (Scoop)", "Nutella and hazelnut gelato folded with crushed wafer pralines", 129.0, true, true, "Scoops"),
                        new DemoItem("Wild Berry Cheesecake Gelato", "Cream cheese gelato swirled with blueberry raspberry compote and graham crumbs", 129.0, true, false, "Scoops"),
                        new DemoItem("Warm Belgian Waffle with Nutella & Banana", "Crispy deep-pocket waffle topped with warm hazelnut spread and sliced banana", 189.0, true, true, "Waffles"),
                        new DemoItem("Classic American Waffle with Maple Syrup", "Golden crisp waffle served with salted dairy butter and Canadian maple syrup", 159.0, true, false, "Waffles"),
                        new DemoItem("Red Velvet Waffle with Cream Cheese", "Ruby waffle with cream cheese drizzle and white chocolate shavings", 199.0, true, false, "Waffles"),
                        new DemoItem("Sizzling Brownie with Vanilla Ice Cream", "Warm fudgy brownie served on a hot skillet with dark chocolate sauce and vanilla scoop", 169.0, true, true, "Sundaes"),
                        new DemoItem("Choco Lava Sundae with Fudge", "Molten lava cake topped with dark chocolate gelato, hot fudge, and chocolate chips", 179.0, true, true, "Sundaes"),
                        new DemoItem("Death by Chocolate Jar Cake", "Layers of chocolate sponge, dark ganache, choco chips and mousse in glass jar", 149.0, true, true, "Jar Cakes"),
                        new DemoItem("Nutella Sea Salt Brownie", "Fudgy brownie marbled with Nutella swirl and sprinkled with sea salt flakes", 119.0, true, false, "Bakes"),
                        new DemoItem("Tiramisu Dessert Tub", "Classic Italian espresso soaked ladyfingers with whipped mascarpone cream", 169.0, true, true, "Desserts"),
                        new DemoItem("Banoffee Pie in a Cup", "Biscuit crust layered with dulce de leche toffee, fresh banana slices and cream", 139.0, true, false, "Desserts"),
                        new DemoItem("Rasmalai Tres Leches Cake", "Cardamom sponge soaked in rich saffron milk and topped with soft rasmalai", 159.0, true, true, "Fusion Desserts"),
                        new DemoItem("Gulab Jamun Sundae with Kesar Ice Cream", "Warm gulab jamuns served with chilled saffron pistachio ice cream", 149.0, true, false, "Fusion Desserts"),
                        new DemoItem("Chocolate Mousse Cup", "Light and airy whipped Belgian chocolate mousse topped with chocolate shavings", 99.0, true, false, "Desserts"),
                        new DemoItem("Mango Chia Seed Pudding", "Organic chia seeds soaked in coconut milk layered with sweet mango purée", 129.0, true, false, "Desserts"),
                        new DemoItem("Warm Churros with Chocolate Dip (4 pcs)", "Spanish fried pastry dough dusted in cinnamon sugar served with hot chocolate dip", 149.0, true, true, "Desserts"),
                        new DemoItem("Hot Fudge Sauce Extra", "Warm dark chocolate fudge topping cup", 35.0, true, false, "Toppings"),
                        new DemoItem("Crushed Oreo Topping", "Crunchy cookie crumbs", 20.0, true, false, "Toppings"),
                        new DemoItem("Roasted Almond Topping", "Slivered toasted almond nuts", 25.0, true, false, "Toppings"),
                        new DemoItem("Rainbow Sprinkles Topping", "Colorful sugar sprinkles", 15.0, true, false, "Toppings"),
                        new DemoItem("Thick Nutella Milkshake", "Rich milkshake blended with real Nutella and vanilla ice cream", 169.0, true, true, "Shakes"),
                        new DemoItem("Strawberry Thickshake", "Fresh strawberry purée blended with ice cream and whole milk", 149.0, true, false, "Shakes"),
                        new DemoItem("Iced Mocha Frappe", "Chilled blended coffee with chocolate syrup and whipped cream crown", 159.0, true, false, "Beverages")
                )
        ));

        // 18. Healthy Food and Beverages
        list.add(new DemoRestaurant(
                "The Green Bowl & Juicery",
                "Nutrient-dense salad bowls, cold-pressed raw juices, macro-balanced protein meals, and smoothie bowls.",
                "Healthy Food and Beverages",
                "Organic quinoa bowls, fresh salads, cold-pressed juices, and healthy breakfasts",
                "Powai, Mumbai",
                19.1176, 72.9060, 4.7, 1340, 20, 30, 25.0, "₹₹",
                true, "Detox Plan: 2 Cold-Pressed Juices at ₹219",
                "https://images.unsplash.com/photo-1540420773420-3366772f4999?w=800&fit=crop&q=80",
                List.of(
                        new DemoItem("Mediterranean Falafel Quinoa Bowl", "Crispy baked falafels, fluffy quinoa, cucumber, cherry tomatoes, hummus and tahini", 269.0, true, true, "Warm Bowls"),
                        new DemoItem("Teriyaki Tofu Brown Rice Bowl", "Pan-seared tofu cubes, steamed edamame, broccoli, carrots over organic brown rice", 249.0, true, true, "Warm Bowls"),
                        new DemoItem("Grilled Peri Peri Chicken Protein Bowl", "Herb grilled chicken breast (35g protein), roasted sweet potatoes, and sautéed greens", 299.0, false, true, "Warm Bowls"),
                        new DemoItem("Mexican Burrito Salad Bowl", "Charred corn, black beans, salsa, guacamole, brown rice and sour cream drizzle", 279.0, true, true, "Warm Bowls"),
                        new DemoItem("Smoked Salmon & Avocado Salad", "Norwegian smoked salmon, avocado slices, capers, baby spinach and lemon vinaigrette", 389.0, false, true, "Salads"),
                        new DemoItem("Classic Greek Salad with Feta", "Crisp cucumbers, vine tomatoes, bell peppers, kalamata olives and Greek feta cheese", 219.0, true, false, "Salads"),
                        new DemoItem("Asian Sesame Crunch Tofu Salad", "Purple cabbage, edamame, shredded carrots, crispy tofu with toasted sesame ginger dressing", 229.0, true, false, "Salads"),
                        new DemoItem("Caesar Salad with Grilled Chicken", "Romaine lettuce, tender chicken strips, parmesan shavings and whole wheat croutons", 269.0, false, true, "Salads"),
                        new DemoItem("Roasted Beetroot & Goat Cheese Salad", "Baby arugula, honey roasted beets, goat cheese crumble and candied walnuts", 249.0, true, false, "Salads"),
                        new DemoItem("Avocado Toast on Multigrain", "Creamy smashed Hass avocado on seeded multigrain bread with pumpkin seeds and chilli flakes", 229.0, true, true, "All-Day Brunch"),
                        new DemoItem("Hummus Platter with Pita & Pickles", "Creamy garlic chickpea hummus served with warm whole wheat pita and marinated olives", 219.0, true, false, "Small Plates"),
                        new DemoItem("Zucchini Noodle Pad Thai (Low Carb)", "Spiralized zucchini noodles tossed with peanuts, bean sprouts, and tangy tamarind lime sauce", 239.0, true, false, "Warm Bowls"),
                        new DemoItem("Steamed Edamame with Pink Salt", "High-protein green soybean pods steamed with Himalayan pink salt", 199.0, true, false, "Small Plates"),
                        new DemoItem("High-Protein Sprouted Moong Salad", "Sprouted moong beans, pomegranate seeds, cucumber, mint, and chaat lemon dressing", 149.0, true, true, "Small Plates"),
                        new DemoItem("Cold-Pressed Green Glow Juice", "Raw cold pressed kale, green apple, cucumber, celery, and ginger (No added sugar)", 129.0, true, true, "Cold-Pressed Juices"),
                        new DemoItem("ABC Detox Juice (300ml)", "Pure cold-pressed apple, beetroot, and carrot with a squeeze of fresh lemon", 119.0, true, true, "Cold-Pressed Juices"),
                        new DemoItem("Citrus Punch Cold-Pressed Juice", "Valencia orange, sweet pineapple, and anti-inflammatory fresh ginger", 119.0, true, false, "Cold-Pressed Juices"),
                        new DemoItem("Pomegranate Pure Cold-Pressed Juice", "100% fresh ruby red pomegranate arils cold-pressed without water or sugar", 149.0, true, true, "Cold-Pressed Juices"),
                        new DemoItem("Tender Coconut Water Fresh", "Naturally isotonic fresh tender coconut water served chilled", 69.0, true, false, "Beverages"),
                        new DemoItem("Berry Blast Smoothie Bowl with Granola", "Blended frozen blueberries, acai, banana topped with toasted chia seed granola", 229.0, true, true, "Smoothie Bowls"),
                        new DemoItem("Tropical Mango Spirulina Smoothie Bowl", "Mango and pineapple smoothie blended with blue spirulina, topped with coconut flakes", 219.0, true, false, "Smoothie Bowls"),
                        new DemoItem("Peanut Butter Banana Protein Shake", "Whey protein isolate (25g), organic peanut butter, banana, and almond milk", 179.0, true, true, "Protein Shakes"),
                        new DemoItem("Whey Protein Green Monster Shake", "Plant protein, spinach, green apple, banana and coconut water blend", 199.0, true, false, "Protein Shakes"),
                        new DemoItem("Overnight Rolled Oats with Chia & Berries", "Rolled oats steeped in almond milk, layered with chia seed pudding and fresh berries", 149.0, true, true, "All-Day Brunch"),
                        new DemoItem("Roasted Almonds & Trail Mix Pouch", "Slow roasted California almonds, walnuts, pumpkin seeds and dried cranberries", 89.0, true, false, "Snacks"),
                        new DemoItem("Ginger Lemon Immunity Shot 60ml", "Potent cold-pressed raw ginger root, turmeric and lemon wellness shot", 49.0, true, false, "Beverages"),
                        new DemoItem("Extra Guacamole Dip", "Freshly mashed avocado dip with lime, coriander, and diced tomatoes", 50.0, true, false, "Sides"),
                        new DemoItem("Honey Mustard Vinaigrette", "Cold pressed olive oil, Dijon mustard and wildflower honey dressing", 30.0, true, false, "Sides")
                )
        ));

        return list;
    }
}
