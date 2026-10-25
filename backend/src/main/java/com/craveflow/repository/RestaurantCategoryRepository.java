package com.craveflow.repository;

import com.craveflow.entity.RestaurantCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RestaurantCategoryRepository extends JpaRepository<RestaurantCategory, UUID> {

    Optional<RestaurantCategory> findByName(String name);

    boolean existsByName(String name);
}
