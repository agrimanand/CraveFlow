package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.*;
import com.craveflow.enums.DiscountType;
import com.craveflow.enums.NotificationType;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.repository.*;
import com.craveflow.util.LocationUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
public class OrderService {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.05");

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PLACED, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.PREPARING, EnumSet.of(OrderStatus.READY_FOR_PICKUP, OrderStatus.CANCELLED),
            OrderStatus.READY_FOR_PICKUP, EnumSet.of(OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.CANCELLED),
            OrderStatus.PICKED_UP, EnumSet.of(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED, OrderStatus.CANCELLED),
            OrderStatus.OUT_FOR_DELIVERY, EnumSet.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED),
            OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class)
    );

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final RestaurantRepository restaurantRepository;
    private final CouponRepository couponRepository;
    private final OrderMapper orderMapper;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final DeliveryRepository deliveryRepository;
    private final PricingService pricingService;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        UserRepository userRepository,
                        AddressRepository addressRepository,
                        RestaurantRepository restaurantRepository,
                        CouponRepository couponRepository,
                        OrderMapper orderMapper,
                        NotificationService notificationService,
                        SimpMessagingTemplate messagingTemplate,
                        DeliveryRepository deliveryRepository,
                        PricingService pricingService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.restaurantRepository = restaurantRepository;
        this.couponRepository = couponRepository;
        this.orderMapper = orderMapper;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.deliveryRepository = deliveryRepository;
        this.pricingService = pricingService;
    }

    @Transactional
    public OrderResponseDto placeOrder(String userEmail, PlaceOrderRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        if (user.getRole() != Role.CUSTOMER) {
            throw new BadRequestException("Only customers can place orders.");
        }

        if (request == null || request.deliveryAddressId() == null) {
            throw new BadRequestException("Delivery address ID is required.");
        }

        Cart cart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new BadRequestException("Cannot place an order with an empty cart."));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Cannot place an order with an empty cart.");
        }

        Restaurant restaurant = cart.getRestaurant();
        if (restaurant == null) {
            throw new BadRequestException("Cart is not associated with any restaurant.");
        }

        // Fresh check on restaurant status
        Restaurant freshRestaurant = restaurantRepository.findById(restaurant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurant.getId()));

        if (!freshRestaurant.isActive()) {
            throw new BadRequestException("Restaurant is currently inactive.");
        }

        if (!freshRestaurant.isOpen()) {
            throw new BadRequestException("Restaurant is currently closed.");
        }

        Address address = addressRepository.findById(request.deliveryAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", request.deliveryAddressId()));

        if (!address.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Delivery address does not belong to the authenticated user.");
        }

        if (freshRestaurant.getLatitude() == null || freshRestaurant.getLongitude() == null) {
            freshRestaurant.setLatitude(12.9716);
            freshRestaurant.setLongitude(77.5946);
        }

        double distance;
        if (address.getLatitude() == null || address.getLongitude() == null) {
            // Assign default coordinates offset from restaurant so checkout never crashes on text-only addresses
            address.setLatitude(freshRestaurant.getLatitude() + 0.015);
            address.setLongitude(freshRestaurant.getLongitude() + 0.015);
            addressRepository.save(address);
            distance = 2.5;
        } else {
            distance = LocationUtils.calculateDistanceKm(
                    address.getLatitude(), address.getLongitude(),
                    freshRestaurant.getLatitude(), freshRestaurant.getLongitude()
            );

            if (distance > 15.0) {
                throw new BadRequestException("Not deliverable to this location. Distance is " + 
                    String.format(Locale.ROOT, "%.1f", distance) + " km, maximum is 15 km.");
            }
        }

        // Initialize the Order
        Order order = Order.builder()
                .user(user)
                .restaurant(freshRestaurant)
                .deliveryAddress(address)
                .status(OrderStatus.PLACED)
                .placedAt(Instant.now())
                .specialInstructions(request.specialInstructions())
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cart.getItems()) {
            FoodItem foodItem = cartItem.getFoodItem();
            if (foodItem == null || !foodItem.isAvailable()) {
                String itemName = foodItem != null ? foodItem.getName() : "Item";
                throw new BadRequestException("Food item '" + itemName + "' is currently unavailable.");
            }

            BigDecimal unitPrice = cartItem.getUnitPrice();
            int quantity = cartItem.getQuantity();
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(itemTotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .foodItem(foodItem)
                    .foodName(foodItem.getName())
                    .unitPrice(unitPrice)
                    .quantity(quantity)
                    .totalPrice(itemTotal)
                    .build();

            orderItems.add(orderItem);
        }

        order.setItems(orderItems);
        order.setSubtotal(subtotal);

        // Server-side recalculation and itemized bill calculation using PricingService
        BillSummaryDto bill = pricingService.calculateBill(
                subtotal,
                freshRestaurant,
                address.getLatitude(),
                address.getLongitude(),
                request.couponCode()
        );

        BigDecimal deliveryAndPlatformFee = bill.deliveryFee().add(bill.platformFee()).setScale(2, RoundingMode.HALF_UP);
        order.setDeliveryFee(deliveryAndPlatformFee);
        order.setTax(bill.totalTax());
        order.setDiscount(bill.discount());
        order.setTotalAmount(bill.totalAmount());

        if (bill.couponCode() != null) {
            couponRepository.findByCode(bill.couponCode()).ifPresent(c -> {
                order.setCoupon(c);
                c.setUsedCount(c.getUsedCount() + 1);
                couponRepository.save(c);
            });
        }

        Order savedOrder = orderRepository.save(order);

        // Clear cart after successful order creation
        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.save(cart);

        // Send notification for order placement
        try {
            notificationService.createNotification(
                    user,
                    NotificationType.ORDER_PLACED,
                    "Order Placed",
                    "Your order #" + savedOrder.getId().toString().substring(0, 8) + " has been placed successfully.",
                    savedOrder
            );
        } catch (Exception ex) {
            log.warn("Failed to send order placed notification for order {}: {}", savedOrder.getId(), ex.getMessage());
        }

        return orderMapper.toResponseDto(savedOrder);
    }

    @Transactional(readOnly = true)
    public BillSummaryDto calculateBill(String userEmail, CalculateBillRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Cart cart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new BadRequestException("Cart is empty."));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty.");
        }

        Restaurant restaurant = cart.getRestaurant();
        if (restaurant == null) {
            throw new BadRequestException("Cart is not associated with any restaurant.");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            FoodItem foodItem = item.getFoodItem();
            if (foodItem != null && foodItem.isAvailable()) {
                subtotal = subtotal.add(foodItem.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }

        Double lat = null;
        Double lng = null;
        if (request != null && request.deliveryAddressId() != null) {
            Address address = addressRepository.findById(request.deliveryAddressId())
                    .orElse(null);
            if (address != null) {
                lat = address.getLatitude();
                lng = address.getLongitude();
            }
        }

        String couponCode = (request != null && request.couponCode() != null && !request.couponCode().isBlank())
                ? request.couponCode().trim()
                : null;

        return pricingService.calculateBill(subtotal, restaurant, lat, lng, couponCode);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponseDto> getCustomerOrders(String userEmail, int page, int size) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "placedAt"));
        Page<Order> orderPage = orderRepository.findByUserId(user.getId(), pageable);

        List<OrderSummaryResponseDto> content = orderPage.getContent().stream()
                .map(orderMapper::toSummaryDto)
                .toList();

        return new PagedResponse<>(
                content,
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages(),
                orderPage.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        validateOrderAccess(user, order);

        return orderMapper.toResponseDto(order);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponseDto> getRestaurantOrders(String userEmail,
                                                                    UUID restaurantId,
                                                                    OrderStatus status,
                                                                    int page,
                                                                    int size) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        if (user.getRole() != Role.ADMIN && !restaurant.getOwner().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to view orders for this restaurant.");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "placedAt"));
        Page<Order> orderPage = (status != null)
                ? orderRepository.findByRestaurantIdAndStatus(restaurantId, status, pageable)
                : orderRepository.findByRestaurantId(restaurantId, pageable);

        List<OrderSummaryResponseDto> content = orderPage.getContent().stream()
                .map(orderMapper::toSummaryDto)
                .toList();

        return new PagedResponse<>(
                content,
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages(),
                orderPage.hasNext()
        );
    }

    @Transactional
    public OrderResponseDto updateOrderStatus(String userEmail, UUID orderId, OrderStatusUpdateRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        boolean hasPermission = false;
        if (user.getRole() == Role.ADMIN || order.getRestaurant().getOwner().getId().equals(user.getId())) {
            hasPermission = true;
        } else if (user.getRole() == Role.DELIVERY_PARTNER) {
            Optional<Delivery> deliveryOpt = deliveryRepository.findByOrderId(orderId);
            if (deliveryOpt.isPresent() && deliveryOpt.get().getDeliveryPartner() != null && deliveryOpt.get().getDeliveryPartner().getUser().getId().equals(user.getId())) {
                hasPermission = true;
            }
        }

        if (!hasPermission) {
            throw new BadRequestException("You do not have permission to update the status of this order.");
        }

        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = request.status();

        if (currentStatus == targetStatus) {
            throw new BadRequestException("Order is already in " + currentStatus + " status.");
        }

        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(currentStatus, Collections.emptySet());
        if (!allowed.contains(targetStatus)) {
            throw new BadRequestException("Cannot transition order status from " + currentStatus + " to " + targetStatus + ".");
        }

        order.setStatus(targetStatus);
        Order updatedOrder = orderRepository.save(order);

        // Synchronize delivery status and timestamps
        Optional<Delivery> deliveryOpt = deliveryRepository.findByOrderId(orderId);
        if (deliveryOpt.isPresent()) {
            Delivery delivery = deliveryOpt.get();
            boolean changed = false;
            if (targetStatus == OrderStatus.PICKED_UP && delivery.getStatus() != com.craveflow.enums.DeliveryStatus.PICKED_UP) {
                delivery.setStatus(com.craveflow.enums.DeliveryStatus.PICKED_UP);
                if (delivery.getPickedUpAt() == null) {
                    delivery.setPickedUpAt(Instant.now());
                }
                changed = true;
            } else if (targetStatus == OrderStatus.OUT_FOR_DELIVERY && delivery.getStatus() != com.craveflow.enums.DeliveryStatus.OUT_FOR_DELIVERY) {
                delivery.setStatus(com.craveflow.enums.DeliveryStatus.OUT_FOR_DELIVERY);
                changed = true;
            } else if (targetStatus == OrderStatus.DELIVERED && delivery.getStatus() != com.craveflow.enums.DeliveryStatus.DELIVERED) {
                delivery.setStatus(com.craveflow.enums.DeliveryStatus.DELIVERED);
                if (delivery.getDeliveredAt() == null) {
                    delivery.setDeliveredAt(Instant.now());
                }
                changed = true;
            }
            if (changed) {
                deliveryRepository.save(delivery);
            }
        }

        // Send notification for order status update
        try {
            NotificationType notifType = mapOrderStatusToNotificationType(targetStatus);
            if (notifType != null) {
                notificationService.createNotification(
                        order.getUser(),
                        notifType,
                        "Order " + formatStatus(targetStatus),
                        "Your order #" + order.getId().toString().substring(0, 8) + " is now " + formatStatus(targetStatus).toLowerCase() + ".",
                        updatedOrder
                );
            }
        } catch (Exception ex) {
            log.warn("Failed to send order status notification for order {}: {}", updatedOrder.getId(), ex.getMessage());
        }

        OrderResponseDto responseDto = orderMapper.toResponseDto(updatedOrder);

        // Broadcast to WebSocket subscribers
        try {
            String destination = "/topic/orders/" + orderId + "/status";
            messagingTemplate.convertAndSend(destination, responseDto);
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket status update for order {}: {}", updatedOrder.getId(), ex.getMessage());
        }

        return responseDto;
    }

    @Transactional
    public OrderResponseDto cancelOrder(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (user.getRole() == Role.CUSTOMER) {
            if (!order.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to cancel this order.");
            }
        } else if (user.getRole() == Role.RESTAURANT_OWNER) {
            if (order.getRestaurant() == null || !order.getRestaurant().getOwner().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to cancel this order.");
            }
        } else if (user.getRole() != Role.ADMIN) {
            throw new BadRequestException("You do not have permission to cancel this order.");
        }

        OrderStatus currentStatus = order.getStatus();
        if (currentStatus == OrderStatus.CANCELLED) {
            throw new BadRequestException("Order is already cancelled.");
        }

        if (currentStatus == OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot cancel an already delivered order.");
        }

        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(currentStatus, Collections.emptySet());
        if (!allowed.contains(OrderStatus.CANCELLED)) {
            throw new BadRequestException("Cannot cancel order in " + currentStatus + " status.");
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order updatedOrder = orderRepository.save(order);

        // Send notification for order cancellation
        try {
            notificationService.createNotification(
                    order.getUser(),
                    NotificationType.ORDER_CANCELLED,
                    "Order Cancelled",
                    "Your order #" + order.getId().toString().substring(0, 8) + " has been cancelled.",
                    updatedOrder
            );
        } catch (Exception ex) {
            log.warn("Failed to send order cancellation notification for order {}: {}", updatedOrder.getId(), ex.getMessage());
        }

        return orderMapper.toResponseDto(updatedOrder);
    }

    private void validateOrderAccess(User user, Order order) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.CUSTOMER) {
            if (!order.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to view this order.");
            }
            return;
        }

        if (user.getRole() == Role.RESTAURANT_OWNER) {
            if (!order.getRestaurant().getOwner().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to view this order.");
            }
            return;
        }

        if (user.getRole() == Role.DELIVERY_PARTNER) {
            Optional<Delivery> deliveryOpt = deliveryRepository.findByOrderId(order.getId());
            if (deliveryOpt.isPresent() && deliveryOpt.get().getDeliveryPartner() != null &&
                    deliveryOpt.get().getDeliveryPartner().getUser().getId().equals(user.getId())) {
                return;
            }
            throw new BadRequestException("You do not have permission to view this order.");
        }

        throw new BadRequestException("You do not have permission to view this order.");
    }

    @Transactional(readOnly = true)
    public boolean hasOrderAccess(String userEmail, UUID orderId) {
        Optional<User> userOpt = userRepository.findByEmail(userEmail);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        if (user.getRole() == Role.ADMIN) return true;

        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isEmpty()) return false;
        Order order = orderOpt.get();

        if (user.getRole() == Role.CUSTOMER) {
            return order.getUser().getId().equals(user.getId());
        }

        if (user.getRole() == Role.RESTAURANT_OWNER) {
            return order.getRestaurant() != null && order.getRestaurant().getOwner().getId().equals(user.getId());
        }

        if (user.getRole() == Role.DELIVERY_PARTNER) {
            Optional<Delivery> deliveryOpt = deliveryRepository.findByOrderId(orderId);
            return deliveryOpt.isPresent() && deliveryOpt.get().getDeliveryPartner() != null &&
                    deliveryOpt.get().getDeliveryPartner().getUser().getId().equals(user.getId());
        }

        return false;
    }

    private BigDecimal applyCoupon(String code, BigDecimal subtotal, Order order) {
        Coupon coupon = couponRepository.findByCode(code.toUpperCase())
                .orElseThrow(() -> new BadRequestException("Invalid coupon code: " + code));

        if (!coupon.isActive()) {
            throw new BadRequestException("Coupon is inactive.");
        }

        Instant now = Instant.now();
        if (now.isBefore(coupon.getValidFrom()) || now.isAfter(coupon.getValidUntil())) {
            throw new BadRequestException("Coupon is expired or not yet active.");
        }

        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BadRequestException("Coupon usage limit has been reached.");
        }

        if (coupon.getMinimumOrderAmount() != null && subtotal.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            throw new BadRequestException("Minimum order amount of " + coupon.getMinimumOrderAmount() + " required for this coupon.");
        }

        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }

        if (coupon.getMaximumDiscount() != null) {
            discount = discount.min(coupon.getMaximumDiscount());
        }

        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);

        order.setCoupon(coupon);
        return discount;
    }

    private NotificationType mapOrderStatusToNotificationType(OrderStatus status) {
        return switch (status) {
            case CONFIRMED -> NotificationType.ORDER_CONFIRMED;
            case PREPARING -> NotificationType.ORDER_PREPARING;
            case OUT_FOR_DELIVERY -> NotificationType.ORDER_OUT_FOR_DELIVERY;
            case DELIVERED -> NotificationType.ORDER_DELIVERED;
            case CANCELLED -> NotificationType.ORDER_CANCELLED;
            default -> null;
        };
    }

    private String formatStatus(OrderStatus status) {
        return switch (status) {
            case PLACED -> "Placed";
            case CONFIRMED -> "Confirmed";
            case PREPARING -> "Being Prepared";
            case READY_FOR_PICKUP -> "Ready for Pickup";
            case PICKED_UP -> "Picked Up";
            case OUT_FOR_DELIVERY -> "Out for Delivery";
            case DELIVERED -> "Delivered";
            case CANCELLED -> "Cancelled";
        };
    }
}
