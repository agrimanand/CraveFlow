package com.craveflow.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "food_items", indexes = {
        @Index(name = "idx_food_item_restaurant", columnList = "restaurant_id"),
        @Index(name = "idx_food_item_category", columnList = "category_id"),
        @Index(name = "idx_food_item_restaurant_available", columnList = "restaurant_id, is_available")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FoodItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private FoodCategory category;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String image;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Builder.Default
    @Column(nullable = false)
    private boolean isVegetarian = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean isBestseller = false;

    @DecimalMin("0.0")
    @DecimalMax("5.0")
    private BigDecimal rating;

    /** Comma-separated ingredient list, e.g. "Beef patty, Cheddar, Brioche bun" */
    @Column(columnDefinition = "TEXT")
    private String ingredients;

    /**
     * Customization groups stored as a JSON array.
     * Shape: [{"id","name","type":"radio|checkbox","required":bool,
     *          "options":[{"id","name","price"}]}]
     */
    @Column(name = "customizations", columnDefinition = "TEXT")
    private String customizationsJson;

    @Builder.Default
    @Column(nullable = false)
    private boolean isAvailable = true;
}
