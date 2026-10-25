package com.craveflow.entity;

import com.craveflow.enums.DeliveryStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "deliveries", indexes = {
        @Index(name = "idx_delivery_order", columnList = "order_id", unique = true),
        @Index(name = "idx_delivery_partner", columnList = "delivery_partner_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Delivery extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_partner_id")
    private DeliveryPartner deliveryPartner;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status;

    private Instant assignedAt;

    private Instant pickedUpAt;

    private Instant deliveredAt;

    private Integer estimatedArrivalMinutes;
}
