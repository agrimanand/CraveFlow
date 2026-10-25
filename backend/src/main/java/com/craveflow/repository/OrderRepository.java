package com.craveflow.repository;

import com.craveflow.entity.Order;
import com.craveflow.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    @EntityGraph(attributePaths = {"user", "restaurant"})
    Page<Order> findByUserId(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "restaurant"})
    Page<Order> findByRestaurantId(UUID restaurantId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "restaurant"})
    Page<Order> findByRestaurantIdAndStatus(UUID restaurantId, OrderStatus status, Pageable pageable);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :id")
    Optional<Order> findByIdWithItems(@Param("id") UUID id);

    List<Order> findByStatusInOrderByPlacedAtDesc(java.util.List<OrderStatus> statuses);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"items", "restaurant", "user"})
    List<Order> findTop20ByOrderByPlacedAtDesc();

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status != :cancelledStatus")
    BigDecimal calculateTotalRevenue(@Param("cancelledStatus") OrderStatus cancelledStatus);
}
