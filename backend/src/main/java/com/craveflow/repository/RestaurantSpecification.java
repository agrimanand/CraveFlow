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
     * Filter by cuisine/category name: matches restaurant categories, descriptions, or food items.
     */
    public static Specification<Restaurant> hasCuisine(String cuisineName) {
        return (root, query, cb) -> {
            if (cuisineName == null || cuisineName.isBlank()) {
                return cb.conjunction();
            }
            String raw = cuisineName.toLowerCase().trim();
            String singular = raw.endsWith("s") && raw.length() > 3 ? raw.substring(0, raw.length() - 1) : raw;

            jakarta.persistence.criteria.Join<Object, Object> categories = root.join("categories", jakarta.persistence.criteria.JoinType.LEFT);

            java.util.List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();

            // 1. Direct or partial category name match
            predicates.add(cb.like(cb.lower(categories.get("name")), "%" + raw + "%"));
            predicates.add(cb.like(cb.lower(categories.get("name")), "%" + singular + "%"));

            // 2. Semantic category mappings
            if (raw.contains("burger")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%fast food%"));
                predicates.add(cb.like(cb.lower(root.get("name")), "%burger%"));
            }
            if (raw.contains("pizza")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%pizza%"));
                predicates.add(cb.like(cb.lower(root.get("name")), "%pizza%"));
            }
            if (raw.contains("asian") || raw.contains("sushi")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%chinese%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%asian%"));
                predicates.add(cb.like(cb.lower(root.get("name")), "%wok%"));
            }
            if (raw.contains("mexican")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%mexican%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%chaat%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%snack%"));
            }
            if (raw.contains("healthy")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%thali%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%vegetarian%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%healthy%"));
                predicates.add(cb.like(cb.lower(root.get("description")), "%healthy%"));
                predicates.add(cb.like(cb.lower(root.get("description")), "%homestyle%"));
            }
            if (raw.contains("dessert") || raw.contains("sweet")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%mithai%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%sweet%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%dessert%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%bakery%"));
            }
            if (raw.contains("coffee") || raw.contains("caf")) {
                predicates.add(cb.like(cb.lower(categories.get("name")), "%caf%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%south indian%"));
                predicates.add(cb.like(cb.lower(categories.get("name")), "%fast food%"));
            }

            // 3. Subquery matching dish names or food item categories
            jakarta.persistence.criteria.Subquery<UUID> foodItemSubquery = query.subquery(UUID.class);
            jakarta.persistence.criteria.Root<FoodItem> foodItemRoot = foodItemSubquery.from(FoodItem.class);
            jakarta.persistence.criteria.Join<Object, Object> foodCatJoin = foodItemRoot.join("category", jakarta.persistence.criteria.JoinType.LEFT);

            java.util.List<jakarta.persistence.criteria.Predicate> foodPreds = new java.util.ArrayList<>();
            foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%" + raw + "%"));
            foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%" + singular + "%"));
            foodPreds.add(cb.like(cb.lower(foodCatJoin.get("name")), "%" + raw + "%"));
            foodPreds.add(cb.like(cb.lower(foodCatJoin.get("name")), "%" + singular + "%"));

            if (raw.contains("burger")) {
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%burger%"));
            }
            if (raw.contains("pizza")) {
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%pizza%"));
            }
            if (raw.contains("coffee")) {
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%coffee%"));
            }
            if (raw.contains("dessert") || raw.contains("sweet")) {
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%jamun%"));
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%jalebi%"));
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%cake%"));
                foodPreds.add(cb.like(cb.lower(foodItemRoot.get("name")), "%kheer%"));
                foodPreds.add(cb.like(cb.lower(foodCatJoin.get("name")), "%dessert%"));
                foodPreds.add(cb.like(cb.lower(foodCatJoin.get("name")), "%sweet%"));
            }

            foodItemSubquery.select(foodItemRoot.get("restaurant").get("id"))
                    .where(
                            cb.isTrue(foodItemRoot.get("isAvailable")),
                            cb.or(foodPreds.toArray(new jakarta.persistence.criteria.Predicate[0]))
                    );

            predicates.add(root.get("id").in(foodItemSubquery));

            query.distinct(true);
            return cb.or(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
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

    /**
     * Filter by Shahbad Markanda locality (e.g. "Model Town", "Ladwa Road", "All Shahbad Markanda").
     */
    public static Specification<Restaurant> servesLocality(String locality) {
        return (root, query, cb) -> {
            if (locality == null || locality.isBlank() || "All Shahbad Markanda".equalsIgnoreCase(locality.trim())) {
                return cb.conjunction();
            }
            String pattern = "%" + locality.toLowerCase().trim() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("serviceableLocalities")), pattern),
                    cb.like(cb.lower(root.get("address")), pattern),
                    cb.like(cb.lower(root.get("serviceableLocalities")), "%all%")
            );
        };
    }
}
