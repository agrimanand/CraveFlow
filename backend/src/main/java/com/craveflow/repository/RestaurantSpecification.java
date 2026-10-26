package com.craveflow.repository;

import com.craveflow.entity.FoodItem;
import com.craveflow.entity.Restaurant;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * JPA Specifications for dynamic restaurant filtering.
 */
public final class RestaurantSpecification {

    private RestaurantSpecification() {
    }

    public static Specification<Restaurant> isActive() {
        return (root, query, cb) -> cb.isTrue(root.get("isActive"));
    }

    public static Specification<Restaurant> minRating(BigDecimal rating) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("rating"), rating);
    }

    public static Specification<Restaurant> maxDeliveryTime(int minutes) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("estimatedDeliveryMin"), minutes);
    }

    public static Specification<Restaurant> isOpen() {
        return (root, query, cb) -> cb.isTrue(root.get("isOpen"));
    }

    public static Specification<Restaurant> priceRange(String priceRange) {
        return (root, query, cb) -> cb.equal(root.get("priceRange"), priceRange);
    }

    public static Specification<Restaurant> search(String searchQuery) {
        return (root, query, cb) -> {
            if (searchQuery == null || searchQuery.isBlank()) {
                return cb.conjunction();
            }
            String pattern = "%" + searchQuery.toLowerCase().trim() + "%";
            jakarta.persistence.criteria.Join<Object, Object> categories = root.join("categories", jakarta.persistence.criteria.JoinType.LEFT);

            // Subquery for dish/menu item name or description matching
            jakarta.persistence.criteria.Subquery<UUID> foodItemSubquery = query.subquery(UUID.class);
            jakarta.persistence.criteria.Root<FoodItem> foodItemRoot = foodItemSubquery.from(FoodItem.class);
            foodItemSubquery.select(foodItemRoot.get("restaurant").get("id"))
                    .where(
                            cb.isTrue(foodItemRoot.get("isAvailable")),
                            cb.or(
                                    cb.like(cb.lower(foodItemRoot.get("name")), pattern),
                                    cb.like(cb.lower(foodItemRoot.get("description")), pattern)
                            )
                    );

            query.distinct(true);
            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern),
                    cb.like(cb.lower(categories.get("name")), pattern),
                    root.get("id").in(foodItemSubquery)
            );
        };
    }

    /**
     * Filter by cuisine/category name (exact case-insensitive match on RestaurantCategory.name).
     */
    public static Specification<Restaurant> hasCuisine(String cuisineName) {
        return (root, query, cb) -> {
            if (cuisineName == null || cuisineName.isBlank()) {
                return cb.conjunction();
            }
            jakarta.persistence.criteria.Join<Object, Object> categories = root.join("categories", jakarta.persistence.criteria.JoinType.INNER);
            query.distinct(true);
            return cb.equal(cb.lower(categories.get("name")), cuisineName.toLowerCase());
        };
    }

    public static Specification<Restaurant> hasVegetarianDishes() {
        return (root, query, cb) -> {
            jakarta.persistence.criteria.Subquery<UUID> vegSubquery = query.subquery(UUID.class);
            jakarta.persistence.criteria.Root<FoodItem> foodItemRoot = vegSubquery.from(FoodItem.class);
            vegSubquery.select(foodItemRoot.get("restaurant").get("id"))
                    .where(
                            cb.isTrue(foodItemRoot.get("isAvailable")),
                            cb.isTrue(foodItemRoot.get("isVegetarian"))
                    );
            return root.get("id").in(vegSubquery);
        };
    }
}
