package com.craveflow.mapper;

import com.craveflow.dto.OrderItemResponseDto;
import com.craveflow.dto.OrderResponseDto;
import com.craveflow.dto.OrderSummaryResponseDto;
import com.craveflow.entity.*;
import com.craveflow.enums.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderMapperTest {

    private OrderMapper orderMapper;

    @BeforeEach
    void setUp() {
        orderMapper = new OrderMapper();
    }

    @Test
    void toResponseDto_mapsAllFieldsCorrectly() {
        User user = User.builder()
                .name("John Doe")
                .email("john@example.com")
                .phone("+919876543210")
                .build();
        user.setId(UUID.randomUUID());

        Restaurant restaurant = Restaurant.builder()
                .name("Burger King")
                .build();
        restaurant.setId(UUID.randomUUID());

        Address address = Address.builder()
                .addressLine1("123 Food Street")
                .addressLine2("Apt 4B")
                .city("Bengaluru")
                .state("Karnataka")
                .postalCode("560001")
                .build();
        address.setId(UUID.randomUUID());

        FoodItem foodItem = FoodItem.builder()
                .name("Whopper")
                .price(new BigDecimal("199.00"))
                .build();
        foodItem.setId(UUID.randomUUID());

        OrderItem item1 = OrderItem.builder()
                .foodItem(foodItem)
                .foodName("Whopper")
                .unitPrice(new BigDecimal("199.00"))
                .quantity(2)
                .totalPrice(new BigDecimal("398.00"))
                .customizations("Extra cheese")
                .build();
        item1.setId(UUID.randomUUID());

        Instant now = Instant.now();
        Order order = Order.builder()
                .user(user)
                .restaurant(restaurant)
                .deliveryAddress(address)
                .status(OrderStatus.PLACED)
                .subtotal(new BigDecimal("398.00"))
                .deliveryFee(new BigDecimal("30.00"))
                .tax(new BigDecimal("19.90"))
                .discount(new BigDecimal("50.00"))
                .totalAmount(new BigDecimal("397.90"))
                .specialInstructions("Please leave at door")
                .placedAt(now)
                .items(List.of(item1))
                .build();
        order.setId(UUID.randomUUID());
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        OrderResponseDto dto = orderMapper.toResponseDto(order);

        assertNotNull(dto);
        assertEquals(order.getId(), dto.id());
        assertEquals(user.getId(), dto.customerId());
        assertEquals("John Doe", dto.customerName());
        assertEquals("john@example.com", dto.customerEmail());
        assertEquals("+919876543210", dto.customerPhone());
        assertEquals(restaurant.getId(), dto.restaurantId());
        assertEquals("Burger King", dto.restaurantName());
        assertEquals(address.getId(), dto.deliveryAddressId());
        assertEquals("123 Food Street, Apt 4B, Bengaluru, Karnataka - 560001", dto.deliveryAddress());
        assertEquals(OrderStatus.PLACED, dto.status());
        assertEquals(new BigDecimal("398.00"), dto.subtotal());
        assertEquals(new BigDecimal("30.00"), dto.deliveryFee());
        assertEquals(new BigDecimal("19.90"), dto.tax());
        assertEquals(new BigDecimal("50.00"), dto.discount());
        assertEquals(new BigDecimal("397.90"), dto.totalAmount());
        assertEquals("Please leave at door", dto.specialInstructions());
        assertEquals(now, dto.placedAt());
        assertEquals(1, dto.items().size());
        assertEquals(item1.getId(), dto.items().get(0).id());
        assertEquals("Whopper", dto.items().get(0).foodName());
    }

    @Test
    void toResponseDto_handlesNullOrder() {
        assertNull(orderMapper.toResponseDto(null));
    }

    @Test
    void toResponseDto_handlesNullAddressAndItems() {
        Order order = Order.builder()
                .status(OrderStatus.PLACED)
                .subtotal(BigDecimal.ZERO)
                .deliveryFee(BigDecimal.ZERO)
                .tax(BigDecimal.ZERO)
                .totalAmount(BigDecimal.ZERO)
                .placedAt(Instant.now())
                .items(null)
                .build();
        order.setId(UUID.randomUUID());

        OrderResponseDto dto = orderMapper.toResponseDto(order);
        assertNotNull(dto);
        assertNull(dto.deliveryAddress());
        assertTrue(dto.items().isEmpty());
    }

    @Test
    void toItemResponseDto_mapsFieldsCorrectly() {
        FoodItem foodItem = FoodItem.builder().name("Fries").build();
        foodItem.setId(UUID.randomUUID());

        OrderItem item = OrderItem.builder()
                .foodItem(foodItem)
                .foodName("Fries")
                .unitPrice(new BigDecimal("99.00"))
                .quantity(3)
                .totalPrice(new BigDecimal("297.00"))
                .build();
        item.setId(UUID.randomUUID());

        OrderItemResponseDto dto = orderMapper.toItemResponseDto(item);
        assertNotNull(dto);
        assertEquals(item.getId(), dto.id());
        assertEquals(foodItem.getId(), dto.foodItemId());
        assertEquals("Fries", dto.foodName());
        assertEquals(new BigDecimal("99.00"), dto.unitPrice());
        assertEquals(3, dto.quantity());
        assertEquals(new BigDecimal("297.00"), dto.totalPrice());
    }

    @Test
    void toSummaryDto_calculatesTotalItemCountCorrectly() {
        User user = User.builder().name("Alice").build();
        user.setId(UUID.randomUUID());
        Restaurant restaurant = Restaurant.builder().name("Pizza Hut").build();
        restaurant.setId(UUID.randomUUID());

        OrderItem item1 = OrderItem.builder().quantity(2).build();
        OrderItem item2 = OrderItem.builder().quantity(3).build();

        Order order = Order.builder()
                .user(user)
                .restaurant(restaurant)
                .status(OrderStatus.PREPARING)
                .totalAmount(new BigDecimal("500.00"))
                .placedAt(Instant.now())
                .items(List.of(item1, item2))
                .build();
        order.setId(UUID.randomUUID());

        OrderSummaryResponseDto summary = orderMapper.toSummaryDto(order);
        assertNotNull(summary);
        assertEquals(order.getId(), summary.id());
        assertEquals("Alice", summary.customerName());
        assertEquals("Pizza Hut", summary.restaurantName());
        assertEquals(OrderStatus.PREPARING, summary.status());
        assertEquals(5, summary.totalItems());
        assertEquals(new BigDecimal("500.00"), summary.totalAmount());
    }

    @Test
    void formatAddress_handlesAllCombinations() {
        assertNull(orderMapper.formatAddress(null));

        Address a1 = Address.builder()
                .addressLine1("10 Main Road")
                .city("Mumbai")
                .state("Maharashtra")
                .postalCode("400001")
                .build();
        assertEquals("10 Main Road, Mumbai, Maharashtra - 400001", orderMapper.formatAddress(a1));

        Address a2 = Address.builder()
                .addressLine1("10 Main Road")
                .addressLine2("")
                .city("Mumbai")
                .state("Maharashtra")
                .postalCode("")
                .build();
        assertEquals("10 Main Road, Mumbai, Maharashtra", orderMapper.formatAddress(a2));
    }
}
