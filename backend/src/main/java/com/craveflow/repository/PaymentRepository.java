package com.craveflow.repository;

import com.craveflow.entity.Payment;
import com.craveflow.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByOrderId(UUID orderId);

    Optional<Payment> findByTransactionReference(String transactionReference);

    Optional<Payment> findByOrderIdAndStatus(UUID orderId, PaymentStatus status);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.order o LEFT JOIN FETCH o.user LEFT JOIN FETCH o.restaurant r LEFT JOIN FETCH r.owner WHERE p.id = :id")
    Optional<Payment> findByIdWithOrder(@Param("id") UUID id);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.order o LEFT JOIN FETCH o.user LEFT JOIN FETCH o.restaurant r LEFT JOIN FETCH r.owner WHERE o.id = :orderId")
    Optional<Payment> findByOrderIdWithOrder(@Param("orderId") UUID orderId);
}
