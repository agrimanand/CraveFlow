package com.craveflow.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "restaurants", indexes = {
        @Index(name = "idx_restaurant_name", columnList = "name"),
        @Index(name = "idx_restaurant_owner", columnList = "owner_id"),
        @Index(name = "idx_restaurant_location", columnList = "latitude, longitude"),
        @Index(name = "idx_restaurant_active_rating", columnList = "is_active, rating")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Restaurant extends BaseEntity {

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String logo;

    private String coverImage;

    @Size(max = 15)
    private String phone;

    @Email
    private String email;

    @Column(nullable = false)
    private String address;

    @Column(length = 500)
    private String serviceableLocalities;

    private Double latitude;

    private Double longitude;

    @Builder.Default
    @DecimalMin("0.0")
    @DecimalMax("5.0")
    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal rating = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false)
    private int reviewCount = 0;

    @Builder.Default
    @PositiveOrZero
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    @Positive
    private Integer estimatedDeliveryMin;

    @Positive
    private Integer estimatedDeliveryMax;

    @Size(max = 10)
    @Column(length = 10)
    private String priceRange;

    /** Human-readable opening hours, e.g. "11:00 AM - 11:00 PM (Mon-Sun)" */
    @Size(max = 120)
    @Column(length = 120)
    private String openingHours;

    @Builder.Default
    @Column(nullable = false)
    private boolean hasOffer = false;

    @Size(max = 120)
    @Column(length = 120)
    private String offerText;

    @Builder.Default
    @Column(nullable = false)
    private boolean isOpen = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Builder.Default
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "restaurant_category_mapping",
            joinColumns = @JoinColumn(name = "restaurant_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<RestaurantCategory> categories = new HashSet<>();
}
