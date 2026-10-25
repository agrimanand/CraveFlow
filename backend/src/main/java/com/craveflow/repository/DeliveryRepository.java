package com.craveflow.repository;

import com.craveflow.entity.Delivery;
import com.craveflow.enums.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

    Optional<Delivery> findByOrderId(UUID orderId);

    List<Delivery> findByDeliveryPartnerId(UUID deliveryPartnerId);

    List<Delivery> findByDeliveryPartnerIdAndStatus(UUID deliveryPartnerId, DeliveryStatus status);

    List<Delivery> findByStatus(DeliveryStatus status);

    @Query("SELECT d FROM Delivery d LEFT JOIN FETCH d.order o LEFT JOIN FETCH o.user LEFT JOIN FETCH o.restaurant r LEFT JOIN FETCH d.deliveryPartner dp LEFT JOIN FETCH dp.user WHERE d.id = :id")
    Optional<Delivery> findByIdWithDetails(@Param("id") UUID id);

    @Query("SELECT d FROM Delivery d LEFT JOIN FETCH d.order o LEFT JOIN FETCH o.user LEFT JOIN FETCH o.restaurant r LEFT JOIN FETCH d.deliveryPartner dp LEFT JOIN FETCH dp.user WHERE o.id = :orderId")
    Optional<Delivery> findByOrderIdWithDetails(@Param("orderId") UUID orderId);
}
