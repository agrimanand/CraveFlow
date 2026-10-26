package com.craveflow.repository;

import com.craveflow.entity.FoodItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FoodItemRepository extends JpaRepository<FoodItem, UUID> {

    Optional<FoodItem> findByRestaurantIdAndName(UUID restaurantId, String name);

    long countByRestaurantId(UUID restaurantId);

    List<FoodItem> findByRestaurantId(UUID restaurantId);

    List<FoodItem> findByRestaurantIdAndIsAvailableTrue(UUID restaurantId);

    List<FoodItem> findByCategoryId(UUID categoryId);

    List<FoodItem> findByRestaurantIdAndIsBestsellerTrue(UUID restaurantId);

    /**
     * Loads every available item for a restaurant in a single query, eagerly joining
     * the category so grouping does not trigger one lazy load per item.
     */
    @Query("""
            SELECT fi FROM FoodItem fi
            LEFT JOIN FETCH fi.category
            WHERE fi.restaurant.id = :restaurantId
              AND fi.isAvailable = true
            ORDER BY fi.name ASC
            """)
    List<FoodItem> findAvailableWithCategoryByRestaurantId(@Param("restaurantId") UUID restaurantId);

    /** Case-insensitive search across item name, description and category name, scoped to one restaurant. */
    @Query("""
            SELECT fi FROM FoodItem fi
            LEFT JOIN FETCH fi.category c
            WHERE fi.restaurant.id = :restaurantId
              AND fi.isAvailable = true
              AND (LOWER(fi.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(fi.description) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY fi.name ASC
            """)
    List<FoodItem> searchAvailableByRestaurantId(@Param("restaurantId") UUID restaurantId,
                                                 @Param("query") String query);

    List<FoodItem> findByCategoryIdAndRestaurantIdAndIsAvailableTrueOrderByNameAsc(UUID categoryId,
                                                                                  UUID restaurantId);

    /** Scoped lookup: an item belonging to a different restaurant resolves to empty. */
    @Query("""
            SELECT fi FROM FoodItem fi
            LEFT JOIN FETCH fi.category
            LEFT JOIN FETCH fi.restaurant
            WHERE fi.id = :itemId
              AND fi.restaurant.id = :restaurantId
            """)
    Optional<FoodItem> findDetailByIdAndRestaurantId(@Param("itemId") UUID itemId,
                                                     @Param("restaurantId") UUID restaurantId);
}
