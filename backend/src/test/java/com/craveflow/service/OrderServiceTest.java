package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.*;
import com.craveflow.enums.DiscountType;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    @Mock
    private DeliveryRepository deliveryRepository;

    private OrderMapper orderMapper;
    private OrderService orderService;

    private User customer;
    private User owner;
    private Restaurant restaurant;
    private Address address;
    private FoodItem foodItem1;
    private FoodItem foodItem2;
    private Cart cart;

    @BeforeEach
    void setUp() {
        orderMapper = new OrderMapper();
        PricingService pricingService = new PricingService(
                new BigDecimal("0.05"),
                new BigDecimal("0.18"),
                new BigDecimal("5.00"),
                new BigDecimal("30.00"),
                new BigDecimal("499.00"),
                new BigDecimal("10.00"),
                15.0,
                couponRepository
        );
        orderService = new OrderService(
                orderRepository,
                cartRepository,
                userRepository,
                addressRepository,
                restaurantRepository,
                couponRepository,
                orderMapper,
                notificationService,
                messagingTemplate,
                deliveryRepository,
                pricingService
        );

        customer = User.builder()
                .name("Alice Customer")
                .email("alice@craveflow.test")
                .role(Role.CUSTOMER)
                .build();
        customer.setId(UUID.randomUUID());

        owner = User.builder()
                .name("Bob Owner")
                .email("bob@craveflow.test")
                .role(Role.RESTAURANT_OWNER)
                .build();
        owner.setId(UUID.randomUUID());

        restaurant = Restaurant.builder()
                .name("Gourmet Burger")
                .deliveryFee(new BigDecimal("40.00"))
                .isOpen(true)
                .isActive(true)
                .owner(owner)
                .latitude(12.9716)
                .longitude(77.5946)
                .build();
        restaurant.setId(UUID.randomUUID());

        address = Address.builder()
                .addressLine1("123 Main St")
                .city("TestCity")
                .state("TestState")
                .postalCode("12345")
                .user(customer)
                .latitude(12.9800) // very close distance ~1km
                .longitude(77.6000)
                .build();
        address.setId(UUID.randomUUID());

        foodItem1 = FoodItem.builder()
                .restaurant(restaurant)
                .name("Cheeseburger")
                .price(new BigDecimal("200.00"))
                .isAvailable(true)
                .build();
        foodItem1.setId(UUID.randomUUID());

        foodItem2 = FoodItem.builder()
                .restaurant(restaurant)
                .name("Fries")
                .price(new BigDecimal("100.00"))
                .isAvailable(true)
                .build();
        foodItem2.setId(UUID.randomUUID());

        CartItem cartItem1 = CartItem.builder()
                .foodItem(foodItem1)
                .quantity(2)
                .unitPrice(new BigDecimal("200.00"))
                .build();
        cartItem1.setId(UUID.randomUUID());

        CartItem cartItem2 = CartItem.builder()
                .foodItem(foodItem2)
                .quantity(1)
                .unitPrice(new BigDecimal("100.00"))
                .build();
        cartItem2.setId(UUID.randomUUID());

        cart = Cart.builder()
                .user(customer)
                .restaurant(restaurant)
                .items(new ArrayList<>(List.of(cartItem1, cartItem2)))
                .build();
        cart.setId(UUID.randomUUID());
    }

    // ── 1. Successful Order Placement ──────────────────────────────────────

    @Test
    void placeOrder_successful_calculatesCorrectPricesAndClearsCart() {
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(address.getId())).thenReturn(Optional.of(address));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), "Extra napkins please");
        OrderResponseDto response = orderService.placeOrder(customer.getEmail(), request);

        assertNotNull(response);
        assertEquals(customer.getId(), response.customerId());
        assertEquals(restaurant.getId(), response.restaurantId());
        assertEquals(OrderStatus.PLACED, response.status());
        assertEquals("Extra napkins please", response.specialInstructions());
        assertNotNull(response.placedAt());

        // subtotal = (200 * 2) + (100 * 1) = 500.00
        assertEquals(new BigDecimal("500.00"), response.subtotal());
        // delivery fee = 0.00 (subtotal 500.00 >= free delivery 499.00 threshold) + 5.00 platform fee = 5.00
        assertEquals(new BigDecimal("5.00"), response.deliveryFee());
        // tax = 500.00 * 0.05 (food GST 25.00) + 5.00 * 0.18 (platform GST 0.90) = 25.90
        assertEquals(new BigDecimal("25.90"), response.tax());
        // discount = 0.00
        assertEquals(new BigDecimal("0.00"), response.discount());
        // total = 500.00 + 5.00 + 25.90 = 530.90
        assertEquals(new BigDecimal("530.90"), response.totalAmount());

        assertEquals(2, response.items().size());
        assertEquals("Cheeseburger", response.items().get(0).foodName());
        assertEquals(2, response.items().get(0).quantity());
        assertEquals(new BigDecimal("200.00"), response.items().get(0).unitPrice());
        assertEquals(new BigDecimal("400.00"), response.items().get(0).totalPrice());

        // Verify cart is cleared
        assertTrue(cart.getItems().isEmpty());
        assertNull(cart.getRestaurant());
        verify(cartRepository).save(cart);
    }

    // ── 2. Order Placement with Coupon ─────────────────────────────────────

    @Test
    void placeOrder_withValidPercentageCoupon_appliesDiscount() {
        Coupon coupon = Coupon.builder()
                .code("SAVE20")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("20.00"))
                .maximumDiscount(new BigDecimal("80.00"))
                .minimumOrderAmount(new BigDecimal("300.00"))
                .validFrom(Instant.now().minus(1, ChronoUnit.DAYS))
                .validUntil(Instant.now().plus(1, ChronoUnit.DAYS))
                .isActive(true)
                .usedCount(0)
                .usageLimit(100)
                .build();

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(address.getId())).thenReturn(Optional.of(address));
        when(couponRepository.findByCode("SAVE20")).thenReturn(Optional.of(coupon));
        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        when(orderRepository.save(orderCaptor.capture())).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), "Handle with care", "SAVE20");
        OrderResponseDto response = orderService.placeOrder(customer.getEmail(), request);
        Order capturedOrder = orderCaptor.getValue();

        // subtotal = 500.00
        // discount = 500 * 20% = 100.00, capped at max 80.00
        assertEquals(new BigDecimal("80.00"), response.discount());
        // total = 500 + 5.00 (platform fee, free delivery) + 25.90 (taxes) - 80.00 = 450.90
        assertEquals(new BigDecimal("450.90"), response.totalAmount());
        assertEquals(1, coupon.getUsedCount());
        verify(couponRepository).save(coupon);
    }

    // ── 3. Empty Cart Validation ───────────────────────────────────────────

    @Test
    void placeOrder_emptyCart_throwsBadRequestException() {
        cart.getItems().clear();
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    // ── 4. Non-Customer Role Validation ────────────────────────────────────

    @Test
    void placeOrder_nonCustomer_throwsBadRequestException() {
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(owner.getEmail(), request));
    }

    // ── 5. Invalid / Non-owned Address Validation ──────────────────────────

    @Test
    void placeOrder_nonOwnedAddress_throwsBadRequestException() {
        User otherUser = User.builder().name("Other").email("other@test.com").build();
        otherUser.setId(UUID.randomUUID());
        Address otherAddress = Address.builder().user(otherUser).build();
        otherAddress.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(otherAddress.getId())).thenReturn(Optional.of(otherAddress));

        PlaceOrderRequest request = new PlaceOrderRequest(otherAddress.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    @Test
    void placeOrder_addressNotFound_throwsResourceNotFoundException() {
        UUID randomAddressId = UUID.randomUUID();
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(randomAddressId)).thenReturn(Optional.empty());

        PlaceOrderRequest request = new PlaceOrderRequest(randomAddressId, null);
        assertThrows(ResourceNotFoundException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    // ── 6. Restaurant Closed / Inactive Validation ─────────────────────────

    @Test
    void placeOrder_restaurantClosed_throwsBadRequestException() {
        restaurant.setOpen(false);
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    @Test
    void placeOrder_restaurantInactive_throwsBadRequestException() {
        restaurant.setActive(false);
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    // ── 7. Unavailable Food Item Validation ────────────────────────────────

    @Test
    void placeOrder_foodItemUnavailable_throwsBadRequestException() {
        foodItem1.setAvailable(false);
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(address.getId())).thenReturn(Optional.of(address));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        assertThrows(BadRequestException.class, () -> orderService.placeOrder(customer.getEmail(), request));
    }

    // ── 8. Customer Order History ──────────────────────────────────────────

    @Test
    void getCustomerOrders_returnsPaginatedSummaries() {
        Order o1 = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .totalAmount(new BigDecimal("300.00"))
                .placedAt(Instant.now())
                .items(List.of(OrderItem.builder().quantity(2).build()))
                .build();
        o1.setId(UUID.randomUUID());

        Page<Order> page = new PageImpl<>(List.of(o1));
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByUserId(eq(customer.getId()), any(Pageable.class))).thenReturn(page);

        PagedResponse<OrderSummaryResponseDto> response = orderService.getCustomerOrders(customer.getEmail(), 0, 10);

        assertEquals(1, response.content().size());
        assertEquals(o1.getId(), response.content().get(0).id());
        assertEquals("Gourmet Burger", response.content().get(0).restaurantName());
        assertEquals(2, response.content().get(0).totalItems());
    }

    // ── 9. Order Detail Access Control ─────────────────────────────────────

    @Test
    void getOrderById_customerViewsOwnOrder_success() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .subtotal(new BigDecimal("500.00"))
                .deliveryFee(new BigDecimal("40.00"))
                .tax(new BigDecimal("25.00"))
                .totalAmount(new BigDecimal("565.00"))
                .placedAt(Instant.now())
                .items(List.of())
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        OrderResponseDto dto = orderService.getOrderById(customer.getEmail(), order.getId());
        assertEquals(order.getId(), dto.id());
    }

    @Test
    void getOrderById_crossCustomerAccess_throwsBadRequestException() {
        User otherCustomer = User.builder().name("Other").email("other@test.com").role(Role.CUSTOMER).build();
        otherCustomer.setId(UUID.randomUUID());

        Order order = Order.builder()
                .user(otherCustomer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.getOrderById(customer.getEmail(), order.getId()));
    }

    // ── 10. Restaurant Owner Order Access ──────────────────────────────────

    @Test
    void getRestaurantOrders_ownerViewsOwnRestaurantOrders_success() {
        Order o1 = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .totalAmount(new BigDecimal("400.00"))
                .placedAt(Instant.now())
                .items(List.of())
                .build();
        o1.setId(UUID.randomUUID());

        Page<Order> page = new PageImpl<>(List.of(o1));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(orderRepository.findByRestaurantId(eq(restaurant.getId()), any(Pageable.class))).thenReturn(page);

        PagedResponse<OrderSummaryResponseDto> response = orderService.getRestaurantOrders(
                owner.getEmail(), restaurant.getId(), null, 0, 10
        );

        assertEquals(1, response.content().size());
        assertEquals(o1.getId(), response.content().get(0).id());
    }

    @Test
    void getRestaurantOrders_nonOwnerAccess_throwsBadRequestException() {
        User nonOwner = User.builder().name("Intruder").email("intruder@test.com").role(Role.RESTAURANT_OWNER).build();
        nonOwner.setId(UUID.randomUUID());

        when(userRepository.findByEmail(nonOwner.getEmail())).thenReturn(Optional.of(nonOwner));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        assertThrows(BadRequestException.class, () ->
                orderService.getRestaurantOrders(nonOwner.getEmail(), restaurant.getId(), null, 0, 10));
    }

    // ── 11. Order Status Updates & State Transitions ───────────────────────

    @Test
    void updateOrderStatus_validTransitions_success() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .subtotal(new BigDecimal("500.00"))
                .deliveryFee(new BigDecimal("40.00"))
                .tax(new BigDecimal("25.00"))
                .totalAmount(new BigDecimal("565.00"))
                .placedAt(Instant.now())
                .items(List.of())
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // PLACED -> CONFIRMED
        OrderStatusUpdateRequest req1 = new OrderStatusUpdateRequest(OrderStatus.CONFIRMED);
        OrderResponseDto res1 = orderService.updateOrderStatus(owner.getEmail(), order.getId(), req1);
        assertEquals(OrderStatus.CONFIRMED, res1.status());

        // CONFIRMED -> PREPARING
        OrderStatusUpdateRequest req2 = new OrderStatusUpdateRequest(OrderStatus.PREPARING);
        OrderResponseDto res2 = orderService.updateOrderStatus(owner.getEmail(), order.getId(), req2);
        assertEquals(OrderStatus.PREPARING, res2.status());

        // PREPARING -> READY_FOR_PICKUP
        OrderStatusUpdateRequest req3 = new OrderStatusUpdateRequest(OrderStatus.READY_FOR_PICKUP);
        OrderResponseDto res3 = orderService.updateOrderStatus(owner.getEmail(), order.getId(), req3);
        assertEquals(OrderStatus.READY_FOR_PICKUP, res3.status());

        // READY_FOR_PICKUP -> OUT_FOR_DELIVERY
        OrderStatusUpdateRequest req4 = new OrderStatusUpdateRequest(OrderStatus.OUT_FOR_DELIVERY);
        OrderResponseDto res4 = orderService.updateOrderStatus(owner.getEmail(), order.getId(), req4);
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, res4.status());

        // OUT_FOR_DELIVERY -> DELIVERED
        OrderStatusUpdateRequest req5 = new OrderStatusUpdateRequest(OrderStatus.DELIVERED);
        OrderResponseDto res5 = orderService.updateOrderStatus(owner.getEmail(), order.getId(), req5);
        assertEquals(OrderStatus.DELIVERED, res5.status());
    }

    @Test
    void updateOrderStatus_invalidTransition_throwsBadRequestException() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.DELIVERED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        // Transitioning from DELIVERED -> PLACED must fail
        OrderStatusUpdateRequest req = new OrderStatusUpdateRequest(OrderStatus.PLACED);
        assertThrows(BadRequestException.class, () ->
                orderService.updateOrderStatus(owner.getEmail(), order.getId(), req));
    }

    @Test
    void updateOrderStatus_sameStatus_throwsBadRequestException() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.CONFIRMED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        OrderStatusUpdateRequest req = new OrderStatusUpdateRequest(OrderStatus.CONFIRMED);
        assertThrows(BadRequestException.class, () ->
                orderService.updateOrderStatus(owner.getEmail(), order.getId(), req));
    }

    @Test
    void updateOrderStatus_nonOwner_throwsBadRequestException() {
        User otherOwner = User.builder().name("Other").email("other@test.com").role(Role.RESTAURANT_OWNER).build();
        otherOwner.setId(UUID.randomUUID());

        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(otherOwner.getEmail())).thenReturn(Optional.of(otherOwner));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        OrderStatusUpdateRequest req = new OrderStatusUpdateRequest(OrderStatus.CONFIRMED);
        assertThrows(BadRequestException.class, () ->
                orderService.updateOrderStatus(otherOwner.getEmail(), order.getId(), req));
    }

    // ── 12. Cart Persistence & Rollback Verification ───────────────────────

    @Test
    void placeOrder_orderSaveFailure_cartRemainsUnchanged() {
        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(cart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(address.getId())).thenReturn(Optional.of(address));
        when(orderRepository.save(any(Order.class))).thenThrow(new RuntimeException("Database error"));

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), "Test note");

        assertThrows(RuntimeException.class, () -> orderService.placeOrder(customer.getEmail(), request));

        // Cart should still have its items intact
        assertEquals(2, cart.getItems().size());
        assertEquals(restaurant, cart.getRestaurant());
        verify(cartRepository, never()).save(cart);
    }

    @Test
    void placeOrder_preservesPriceSnapshotAndHistoricalIntegrity() {
        CartItem customCartItem = CartItem.builder()
                .foodItem(foodItem1)
                .quantity(3)
                .unitPrice(new BigDecimal("200.00"))
                .build();
        customCartItem.setId(UUID.randomUUID());

        Cart singleItemCart = Cart.builder()
                .user(customer)
                .restaurant(restaurant)
                .items(new ArrayList<>(List.of(customCartItem)))
                .build();
        singleItemCart.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserIdWithItems(customer.getId())).thenReturn(Optional.of(singleItemCart));
        when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
        when(addressRepository.findById(address.getId())).thenReturn(Optional.of(address));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        PlaceOrderRequest request = new PlaceOrderRequest(address.getId(), null);
        OrderResponseDto response = orderService.placeOrder(customer.getEmail(), request);

        // Even if foodItem price changes on the menu later:
        foodItem1.setPrice(new BigDecimal("999.00"));

        assertEquals(1, response.items().size());
        assertEquals(new BigDecimal("200.00"), response.items().get(0).unitPrice());
        assertEquals(new BigDecimal("600.00"), response.items().get(0).totalPrice());
    }

    // ── 13. Customer Order Cancellation ────────────────────────────────────

    @Test
    void cancelOrder_placedOrder_success() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .subtotal(new BigDecimal("200.00"))
                .deliveryFee(new BigDecimal("40.00"))
                .tax(new BigDecimal("10.00"))
                .totalAmount(new BigDecimal("250.00"))
                .placedAt(Instant.now())
                .items(List.of())
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponseDto response = orderService.cancelOrder(customer.getEmail(), order.getId());

        assertEquals(OrderStatus.CANCELLED, response.status());
        verify(orderRepository).save(order);
    }

    @Test
    void cancelOrder_alreadyDelivered_throwsBadRequestException() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.DELIVERED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.cancelOrder(customer.getEmail(), order.getId()));
    }

    @Test
    void cancelOrder_alreadyCancelled_throwsBadRequestException() {
        Order order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.CANCELLED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.cancelOrder(customer.getEmail(), order.getId()));
    }

    @Test
    void cancelOrder_otherCustomerOrder_throwsBadRequestException() {
        User otherCustomer = User.builder().name("Other").email("other@test.com").role(Role.CUSTOMER).build();
        otherCustomer.setId(UUID.randomUUID());

        Order order = Order.builder()
                .user(otherCustomer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .build();
        order.setId(UUID.randomUUID());

        when(userRepository.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));
        when(orderRepository.findByIdWithItems(order.getId())).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.cancelOrder(customer.getEmail(), order.getId()));
    }
}
