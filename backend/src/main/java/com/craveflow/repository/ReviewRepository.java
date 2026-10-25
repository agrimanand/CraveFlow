package com.craveflow.repository;

import com.craveflow.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Page<Review> findByRestaurantId(UUID restaurantId, Pageable pageable);

    Page<Review> findByUserId(UUID userId, Pageable pageable);

    boolean existsByUserIdAndOrderId(UUID userId, UUID orderId);

    Optional<Review> findByOrderId(UUID orderId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.restaurant.id = :restaurantId")
    Double calculateAverageRatingByRestaurantId(@Param("restaurantId") UUID restaurantId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.restaurant.id = :restaurantId")
    int countByRestaurantId(@Param("restaurantId") UUID restaurantId);

    @Query("SELECT r FROM Review r LEFT JOIN FETCH r.user LEFT JOIN FETCH r.restaurant LEFT JOIN FETCH r.order WHERE r.id = :id")
    Optional<Review> findByIdWithDetails(@Param("id") UUID id);
}
