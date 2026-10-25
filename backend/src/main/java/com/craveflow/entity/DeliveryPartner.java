package com.craveflow.entity;

import com.craveflow.enums.VehicleType;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "delivery_partners", indexes = {
        @Index(name = "idx_delivery_partner_user", columnList = "user_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryPartner extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private VehicleType vehicleType;

    @Column(length = 20)
    private String vehicleNumber;

    @Builder.Default
    @Column(nullable = false)
    private boolean isOnline = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean isAvailable = true;

    private Double currentLatitude;

    private Double currentLongitude;

    @Builder.Default
    @DecimalMin("0.0")
    @DecimalMax("5.0")
    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal rating = BigDecimal.ZERO;

    @Builder.Default
    @PositiveOrZero
    @Column(nullable = false)
    private int totalDeliveries = 0;
}
