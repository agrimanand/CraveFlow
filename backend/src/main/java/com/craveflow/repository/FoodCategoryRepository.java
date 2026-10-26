package com.craveflow.repository;

import com.craveflow.entity.FoodCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FoodCategoryRepository extends JpaRepository<FoodCategory, UUID> {

    List<FoodCategory> findByRestaurantIdOrderByDisplayOrderAsc(UUID restaurantId);

    Optional<FoodCategory> findByRestaurantIdAndName(UUID restaurantId, String name);

    /** Scoped lookup so a category from another restaurant is never returned. */
    Optional<FoodCategory> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    boolean existsByIdAndRestaurantId(UUID id, UUID restaurantId);
}
