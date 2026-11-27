package com.craveflow.service;

import com.craveflow.dto.PagedResponse;
import com.craveflow.dto.RestaurantDetailResponse;
import com.craveflow.dto.RestaurantResponse;
import com.craveflow.entity.FoodItem;
import com.craveflow.entity.Restaurant;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.RestaurantMapper;
import com.craveflow.repository.FoodItemRepository;
import com.craveflow.repository.UserRepository;
import com.craveflow.util.LocationUtils;
import com.craveflow.repository.RestaurantRepository;
import com.craveflow.repository.RestaurantSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RestaurantService {

    private static final double MAX_DELIVERY_RADIUS_KM = 15.0;
    private static final BigDecimal BASE_DELIVERY_FEE = new BigDecimal("30.00");
    private static final BigDecimal FEE_PER_KM = new BigDecimal("10.00");
    private static final int BASE_FEE_RADIUS_KM = 3;
    private static final int MINUTES_PER_KM = 5;

    private final RestaurantRepository restaurantRepository;
    private final RestaurantMapper restaurantMapper;
    private final UserRepository userRepository;
    private final FoodItemRepository foodItemRepository;

    public RestaurantService(RestaurantRepository restaurantRepository,
                             RestaurantMapper restaurantMapper,
                             UserRepository userRepository,
                             FoodItemRepository foodItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.restaurantMapper = restaurantMapper;
        this.userRepository = userRepository;
        this.foodItemRepository = foodItemRepository;
    }

    public PagedResponse<RestaurantResponse> getRestaurants(
            String query,
            int page,
            int size,
            String sortBy,
            BigDecimal minRating,
            Integer maxDeliveryTime,
            String priceRange,
            Boolean openNow,
            String cuisine,
            Double userLat,
            Double userLng
    ) {
        return getRestaurants(query, page, size, sortBy, minRating, maxDeliveryTime, priceRange, openNow, cuisine, false, userLat, userLng);
    }

    public PagedResponse<RestaurantResponse> getRestaurants(
            String query,
            int page,
            int size,
            String sortBy,
            BigDecimal minRating,
            Integer maxDeliveryTime,
            String priceRange,
            Boolean openNow,
            String cuisine,
            Boolean vegetarianOnly,
            Double userLat,
            Double userLng
    ) {
        return getRestaurants(query, page, size, sortBy, minRating, maxDeliveryTime, priceRange, openNow, cuisine, vegetarianOnly, null, userLat, userLng);
    }

    public PagedResponse<RestaurantResponse> getRestaurants(
            String query,
            int page,
            int size,
            String sortBy,
            BigDecimal minRating,
            Integer maxDeliveryTime,
            String priceRange,
            Boolean openNow,
            String cuisine,
            Boolean vegetarianOnly,
            String locality,
            Double userLat,
            Double userLng
    ) {
        Specification<Restaurant> spec = Specification.where(RestaurantSpecification.isActive());

        if (query != null && !query.isBlank()) {
            spec = spec.and(RestaurantSpecification.search(query.trim()));
        }
        if (locality != null && !locality.isBlank()) {
            spec = spec.and(RestaurantSpecification.servesLocality(locality.trim()));
        }
        if (cuisine != null && !cuisine.isBlank()) {
            spec = spec.and(RestaurantSpecification.hasCuisine(cuisine.trim()));
        }
        if (minRating != null) {
            spec = spec.and(RestaurantSpecification.minRating(minRating));
        }
        if (maxDeliveryTime != null) {
            spec = spec.and(RestaurantSpecification.maxDeliveryTime(maxDeliveryTime));
        }
        if (priceRange != null && !priceRange.isBlank()) {
            spec = spec.and(RestaurantSpecification.priceRange(priceRange));
        }
        if (Boolean.TRUE.equals(openNow)) {
            spec = spec.and(RestaurantSpecification.isOpen());
        }
        if (Boolean.TRUE.equals(vegetarianOnly)) {
            spec = spec.and(RestaurantSpecification.hasVegetarianDishes());
        }

        Sort sort = resolveSort(sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Restaurant> restaurants = restaurantRepository.findAll(spec, pageable);

        // Map and dynamically compute delivery info if user coordinates provided
        java.util.List<RestaurantResponse> mappedResponses = restaurants.getContent().stream()
                .map(r -> mapWithDynamicDelivery(r, userLat, userLng))
                .toList();

        return new PagedResponse<>(
                mappedResponses,
                restaurants.getNumber(),
                restaurants.getSize(),
                restaurants.getTotalElements(),
                restaurants.getTotalPages(),
                restaurants.hasNext()
        );
    }

    public PagedResponse<RestaurantResponse> searchRestaurants(String query, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "rating"));
        Page<Restaurant> restaurants = restaurantRepository.search(query.trim(), pageable);
        return toPagedResponse(restaurants);
    }

    public RestaurantDetailResponse getRestaurantById(UUID id) {
        Restaurant restaurant = restaurantRepository.findByIdWithCategories(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", id));
        return restaurantMapper.toDetailResponse(restaurant);
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "rating");
        }

        return switch (sortBy.toLowerCase()) {
            case "rating" -> Sort.by(Sort.Direction.DESC, "rating");
            case "fastest" -> Sort.by(Sort.Direction.ASC, "estimatedDeliveryMin");
            case "nearest" -> Sort.by(Sort.Direction.ASC, "deliveryFee"); // proxy for distance until geo is implemented
            case "price" -> Sort.by(Sort.Direction.ASC, "priceRange");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "rating"); // recommended
        };
    }

    private PagedResponse<RestaurantResponse> toPagedResponse(Page<Restaurant> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(r -> mapWithDynamicDelivery(r, null, null)).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext()
        );
    }

    private RestaurantResponse mapWithDynamicDelivery(Restaurant restaurant, Double userLat, Double userLng) {
        RestaurantResponse base = restaurantMapper.toResponse(restaurant);
        if (userLat == null || userLng == null || restaurant.getLatitude() == null || restaurant.getLongitude() == null) {
            return base;
        }

        double distance = LocationUtils.calculateDistanceKm(userLat, userLng, restaurant.getLatitude(), restaurant.getLongitude());
        
        // Calculate dynamic fee with reasonable upper cap for distance scaling
        BigDecimal deliveryFee = BASE_DELIVERY_FEE;
        if (distance > BASE_FEE_RADIUS_KM) {
            double extraKm = Math.min(distance - BASE_FEE_RADIUS_KM, 25.0);
            BigDecimal extraFee = FEE_PER_KM.multiply(BigDecimal.valueOf(Math.ceil(extraKm)));
            deliveryFee = deliveryFee.add(extraFee);
        }
        deliveryFee = deliveryFee.setScale(2, java.math.RoundingMode.HALF_UP);

        // Calculate dynamic ETA with reasonable upper cap
        int prepTime = restaurant.getEstimatedDeliveryMin() != null ? restaurant.getEstimatedDeliveryMin() : 15;
        int deliveryTime = (int) Math.min(Math.ceil(distance * MINUTES_PER_KM), 60);
        int totalMin = prepTime + deliveryTime;
        int totalMax = totalMin + 10;

        return new RestaurantResponse(
                base.id(), base.name(), base.description(), base.logo(), base.coverImage(),
                base.rating(), base.reviewCount(), deliveryFee, totalMin, totalMax, 
                Math.round(distance * 10.0) / 10.0, // distance rounded to 1 decimal
                base.priceRange(), base.isOpen(), base.isVegetarian(), base.categories(), 
                base.hasOffer(), base.offerText(),
                base.address(), base.serviceableLocalities()
        );
    }

    public RestaurantDetailResponse getMyRestaurant(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        List<Restaurant> list = restaurantRepository.findByOwnerId(user.getId());
        if (list.isEmpty()) {
            if (user.getRole() == Role.ADMIN) {
                // For admin convenience, fallback to first available restaurant
                return restaurantRepository.findAll().stream().findFirst()
                        .map(restaurantMapper::toDetailResponse)
                        .orElseThrow(() -> new ResourceNotFoundException("No restaurants found in platform"));
            }
            throw new ResourceNotFoundException("Restaurant not found for owner");
        }
        return restaurantMapper.toDetailResponse(list.get(0));
    }

    @Transactional
    public boolean toggleItemAvailability(String userEmail, UUID restaurantId, UUID itemId, boolean available) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        if (user.getRole() != Role.ADMIN && user.getRole() != Role.SUPER_ADMIN && !restaurant.getOwner().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to manage this restaurant's menu.");
        }

        FoodItem item = foodItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("FoodItem", "id", itemId));

        if (!item.getRestaurant().getId().equals(restaurantId)) {
            throw new BadRequestException("Food item does not belong to this restaurant.");
        }

        item.setAvailable(available);
        foodItemRepository.save(item);
        return available;
    }

    @Transactional
    public RestaurantDetailResponse toggleRestaurantOpenStatus(String userEmail, UUID restaurantId, boolean isOpen) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        if (user.getRole() != Role.ADMIN && user.getRole() != Role.SUPER_ADMIN && !restaurant.getOwner().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to manage this restaurant.");
        }

        restaurant.setOpen(isOpen);
        Restaurant saved = restaurantRepository.save(restaurant);
        return restaurantMapper.toDetailResponse(saved);
    }
}
