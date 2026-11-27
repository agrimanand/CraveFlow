package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.Order;
import com.craveflow.entity.Payment;
import com.craveflow.entity.User;
import com.craveflow.enums.NotificationType;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.PaymentMethod;
import com.craveflow.enums.PaymentStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.OrderMapper;
import com.craveflow.mapper.PaymentMapper;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.PaymentRepository;
import com.craveflow.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
public class PaymentService {

    private static final Map<PaymentStatus, Set<PaymentStatus>> VALID_TRANSITIONS = Map.of(
            PaymentStatus.PENDING, EnumSet.of(PaymentStatus.SUCCESS, PaymentStatus.FAILED),
            PaymentStatus.SUCCESS, EnumSet.of(PaymentStatus.REFUNDED),
            PaymentStatus.FAILED, EnumSet.noneOf(PaymentStatus.class),
            PaymentStatus.REFUNDED, EnumSet.noneOf(PaymentStatus.class)
    );

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentMapper paymentMapper;
    private final NotificationService notificationService;

    @Value("${app.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    @Autowired(required = false)
    private OrderMapper orderMapper;

    public void setRazorpayKeys(String keyId, String keySecret) {
        this.razorpayKeyId = keyId;
        this.razorpayKeySecret = keySecret;
    }

    public void setMessagingTemplate(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void setOrderMapper(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          UserRepository userRepository,
                          PaymentMapper paymentMapper,
                          NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.paymentMapper = paymentMapper;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentResponseDto createPayment(String userEmail, PaymentRequestDto request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        if (request == null || request.orderId() == null) {
            throw new BadRequestException("Order ID is required.");
        }

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", request.orderId()));

        if (user.getRole() == Role.CUSTOMER && !order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Order does not belong to the authenticated user.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot pay for a cancelled order.");
        }

        if (paymentRepository.findByOrderId(order.getId()).isPresent()) {
            throw new BadRequestException("A payment already exists for this order.");
        }

        if (request.amount() == null || request.amount().compareTo(order.getTotalAmount()) != 0) {
            throw new BadRequestException("Payment amount does not match the order total amount.");
        }

        String txnRef = request.transactionReference();
        if (txnRef == null || txnRef.isBlank()) {
            txnRef = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        }

        Payment payment = Payment.builder()
                .order(order)
                .method(request.method())
                .status(PaymentStatus.PENDING)
                .transactionReference(txnRef)
                .amount(request.amount())
                .paidAt(null)
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        return paymentMapper.toResponseDto(savedPayment);
    }

    @Transactional
    public PaymentResponseDto processSandboxPayment(String userEmail, UUID paymentId, boolean simulateSuccess) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Payment payment = paymentRepository.findByIdWithOrder(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", paymentId));

        validatePaymentAccess(user, payment);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException("Payment is already in " + payment.getStatus() + " status.");
        }

        if (simulateSuccess) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now());
            if (payment.getTransactionReference() == null || payment.getTransactionReference().isBlank()) {
                payment.setTransactionReference("SANDBOX-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
            }
            try {
                notificationService.createNotification(
                        payment.getOrder().getUser(),
                        NotificationType.PAYMENT_SUCCESS,
                        "Payment Successful",
                        "Payment for order #" + payment.getOrder().getId().toString().substring(0, 8) + " was successful.",
                        payment.getOrder()
                );
            } catch (Exception ex) {
                log.warn("Failed to send payment notification: {}", ex.getMessage());
            }
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            try {
                notificationService.createNotification(
                        payment.getOrder().getUser(),
                        NotificationType.PAYMENT_FAILED,
                        "Payment Failed",
                        "Payment for order #" + payment.getOrder().getId().toString().substring(0, 8) + " failed. Please retry.",
                        payment.getOrder()
                );
            } catch (Exception ex) {
                log.warn("Failed to send payment notification: {}", ex.getMessage());
            }
        }

        Payment updatedPayment = paymentRepository.save(payment);
        return paymentMapper.toResponseDto(updatedPayment);
    }

    @Transactional
    public PaymentResponseDto createAndProcessSandboxPayment(String userEmail, PaymentRequestDto request) {
        PaymentResponseDto created = createPayment(userEmail, request);
        if (request.method() == com.craveflow.enums.PaymentMethod.CASH_ON_DELIVERY) {
            return created;
        }
        return processSandboxPayment(userEmail, created.id(), true);
    }

    @Transactional(readOnly = true)
    public PaymentResponseDto getPaymentById(String userEmail, UUID paymentId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Payment payment = paymentRepository.findByIdWithOrder(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", paymentId));

        validatePaymentAccess(user, payment);
        return paymentMapper.toResponseDto(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponseDto getPaymentByOrderId(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Payment payment = paymentRepository.findByOrderIdWithOrder(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "orderId", orderId));

        validatePaymentAccess(user, payment);
        return paymentMapper.toResponseDto(payment);
    }

    @Transactional
    public PaymentResponseDto updatePaymentStatus(String userEmail, UUID paymentId, PaymentStatusUpdateRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Payment payment = paymentRepository.findByIdWithOrder(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", paymentId));

        if (user.getRole() != Role.ADMIN &&
                (payment.getOrder().getRestaurant() == null ||
                 !payment.getOrder().getRestaurant().getOwner().getId().equals(user.getId()))) {
            throw new BadRequestException("You do not have permission to update payment status.");
        }

        PaymentStatus currentStatus = payment.getStatus();
        PaymentStatus targetStatus = request.status();

        if (currentStatus == targetStatus) {
            throw new BadRequestException("Payment is already in " + currentStatus + " status.");
        }

        Set<PaymentStatus> allowed = VALID_TRANSITIONS.getOrDefault(currentStatus, Collections.emptySet());
        if (!allowed.contains(targetStatus)) {
            throw new BadRequestException("Cannot transition payment status from " + currentStatus + " to " + targetStatus + ".");
        }

        payment.setStatus(targetStatus);
        if (targetStatus == PaymentStatus.SUCCESS) {
            payment.setPaidAt(Instant.now());
        }

        Payment updatedPayment = paymentRepository.save(payment);

        // Send notification for payment status change
        try {
            Order order = payment.getOrder();
            User customer = order.getUser();
            if (targetStatus == PaymentStatus.SUCCESS) {
                notificationService.createNotification(
                        customer,
                        NotificationType.PAYMENT_SUCCESS,
                        "Payment Successful",
                        "Payment for order #" + order.getId().toString().substring(0, 8) + " was successful.",
                        order
                );
            } else if (targetStatus == PaymentStatus.FAILED) {
                notificationService.createNotification(
                        customer,
                        NotificationType.PAYMENT_FAILED,
                        "Payment Failed",
                        "Payment for order #" + order.getId().toString().substring(0, 8) + " has failed. Please try again.",
                        order
                );
            }
        } catch (Exception ex) {
            log.warn("Failed to send payment notification for payment {}: {}", updatedPayment.getId(), ex.getMessage());
        }

        return paymentMapper.toResponseDto(updatedPayment);
    }

    @Transactional
    public PaymentResponseDto refundPayment(String userEmail, UUID paymentId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Payment payment = paymentRepository.findByIdWithOrder(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", paymentId));

        if (user.getRole() != Role.ADMIN &&
                (payment.getOrder().getRestaurant() == null ||
                 !payment.getOrder().getRestaurant().getOwner().getId().equals(user.getId()))) {
            throw new BadRequestException("You do not have permission to refund this payment.");
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException("Only successful payments can be refunded.");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        Payment updatedPayment = paymentRepository.save(payment);
        return paymentMapper.toResponseDto(updatedPayment);
    }

    private void validatePaymentAccess(User user, Payment payment) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.CUSTOMER) {
            if (!payment.getOrder().getUser().getId().equals(user.getId())) {
                throw new BadRequestException("You do not have permission to view this payment.");
            }
            return;
        }

        if (user.getRole() == Role.RESTAURANT_OWNER) {
            if (payment.getOrder().getRestaurant() != null &&
                    payment.getOrder().getRestaurant().getOwner().getId().equals(user.getId())) {
                return;
            }
            throw new BadRequestException("You do not have permission to view this payment.");
        }

        throw new BadRequestException("You do not have permission to view this payment.");
    }

    @Transactional
    public RazorpayOrderResponse createRazorpayOrder(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new BadRequestException("Order does not belong to the authenticated user.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot create payment for a cancelled order.");
        }

        Optional<Payment> existingPayment = paymentRepository.findByOrderId(order.getId());
        if (existingPayment.isPresent() && existingPayment.get().getStatus() == PaymentStatus.SUCCESS) {
            throw new BadRequestException("This order has already been paid successfully.");
        }

        if (razorpayKeyId == null || razorpayKeyId.isBlank() || razorpayKeySecret == null || razorpayKeySecret.isBlank()) {
            throw new BadRequestException("Razorpay test keys are not configured on the server. Please set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET environment variables or use Cash on Delivery.");
        }

        long amountInPaise = order.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValue();

        Map<String, Object> rzpRequest = Map.of(
                "amount", amountInPaise,
                "currency", "INR",
                "receipt", "rcpt_" + order.getId().toString().substring(0, 8),
                "notes", Map.of("orderId", order.getId().toString(), "userEmail", userEmail)
        );

        String credentials = Base64.getEncoder().encodeToString((razorpayKeyId + ":" + razorpayKeySecret).getBytes(StandardCharsets.UTF_8));
        String razorpayOrderId;

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = RestClient.create()
                    .post()
                    .uri("https://api.razorpay.com/v1/orders")
                    .header("Authorization", "Basic " + credentials)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(rzpRequest)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey("id")) {
                throw new BadRequestException("Failed to initiate Razorpay order: empty response from payment gateway.");
            }
            razorpayOrderId = (String) response.get("id");
        } catch (Exception ex) {
            log.error("Failed to create Razorpay order for order {}: {}", orderId, ex.getMessage(), ex);
            throw new BadRequestException("Razorpay order creation failed: " + ex.getMessage());
        }

        Payment payment = existingPayment.orElseGet(() -> Payment.builder()
                .order(order)
                .amount(order.getTotalAmount())
                .method(PaymentMethod.UPI)
                .build());

        payment.setStatus(PaymentStatus.PENDING);
        payment.setTransactionReference(razorpayOrderId);
        payment.setMethod(PaymentMethod.UPI);
        paymentRepository.save(payment);

        return new RazorpayOrderResponse(
                razorpayOrderId,
                razorpayKeyId,
                order.getTotalAmount(),
                "INR",
                order.getId()
        );
    }

    @Transactional
    public PaymentResponseDto verifyRazorpayPayment(String userEmail, RazorpayVerifyRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", request.orderId()));

        if (!order.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new BadRequestException("Order does not belong to the authenticated user.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot verify payment for a cancelled order.");
        }

        Optional<Payment> existingPaymentOpt = paymentRepository.findByOrderId(order.getId());
        if (existingPaymentOpt.isPresent() && existingPaymentOpt.get().getStatus() == PaymentStatus.SUCCESS) {
            return paymentMapper.toResponseDto(existingPaymentOpt.get());
        }

        if (razorpayKeySecret == null || razorpayKeySecret.isBlank()) {
            throw new BadRequestException("Razorpay secret is not configured on the server.");
        }

        // Verify cryptographic HMAC-SHA256 signature
        try {
            String data = request.razorpayOrderId() + "|" + request.razorpayPaymentId();
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = HexFormat.of().formatHex(hash);

            if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8), request.razorpaySignature().getBytes(StandardCharsets.UTF_8))) {
                log.warn("Razorpay signature verification failed for order {}", request.orderId());
                existingPaymentOpt.ifPresent(p -> {
                    p.setStatus(PaymentStatus.FAILED);
                    paymentRepository.save(p);
                });
                throw new BadRequestException("Payment verification failed: Invalid cryptographic signature.");
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Signature calculation error for order {}: {}", request.orderId(), ex.getMessage(), ex);
            throw new BadRequestException("Cryptographic verification error: " + ex.getMessage());
        }

        Payment payment = existingPaymentOpt.orElseGet(() -> Payment.builder()
                .order(order)
                .amount(order.getTotalAmount())
                .method(PaymentMethod.UPI)
                .build());

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(Instant.now());
        payment.setTransactionReference(request.razorpayPaymentId());
        Payment savedPayment = paymentRepository.save(payment);

        if (order.getStatus() == OrderStatus.PLACED) {
            order.setStatus(OrderStatus.CONFIRMED);
            orderRepository.save(order);
        }

        // Notify customer
        try {
            notificationService.createNotification(
                    order.getUser(),
                    NotificationType.PAYMENT_SUCCESS,
                    "Payment Successful",
                    "Payment of ₹" + order.getTotalAmount() + " for order #" + order.getId().toString().substring(0, 8) + " was verified successfully.",
                    order
            );
        } catch (Exception ex) {
            log.warn("Failed to send payment success notification: {}", ex.getMessage());
        }

        // Broadcast WebSocket order update
        try {
            if (messagingTemplate != null && orderMapper != null) {
                messagingTemplate.convertAndSend("/topic/orders/" + order.getId() + "/status", orderMapper.toResponseDto(order));
            }
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket status for order {}: {}", order.getId(), ex.getMessage());
        }

        return paymentMapper.toResponseDto(savedPayment);
    }

    @Transactional
    public PaymentResponseDto processCashOnDelivery(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new BadRequestException("Order does not belong to the authenticated user.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot select payment for a cancelled order.");
        }

        Optional<Payment> existingPaymentOpt = paymentRepository.findByOrderId(order.getId());
        Payment payment;
        if (existingPaymentOpt.isPresent()) {
            payment = existingPaymentOpt.get();
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new BadRequestException("Order is already paid.");
            }
            payment.setMethod(PaymentMethod.CASH_ON_DELIVERY);
            payment.setStatus(PaymentStatus.PENDING);
        } else {
            payment = Payment.builder()
                    .order(order)
                    .amount(order.getTotalAmount())
                    .method(PaymentMethod.CASH_ON_DELIVERY)
                    .status(PaymentStatus.PENDING)
                    .transactionReference("COD-" + order.getId().toString().substring(0, 8).toUpperCase())
                    .build();
        }

        Payment savedPayment = paymentRepository.save(payment);

        // Keep order in PLACED status so restaurant can review and accept/reject it
        log.info("Order {} payment method set to CASH_ON_DELIVERY (Pending collection)", order.getId());

        // Broadcast WebSocket order update
        try {
            if (messagingTemplate != null && orderMapper != null) {
                messagingTemplate.convertAndSend("/topic/orders/" + order.getId() + "/status", orderMapper.toResponseDto(order));
            }
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket status for order {}: {}", order.getId(), ex.getMessage());
        }

        return paymentMapper.toResponseDto(savedPayment);
    }

    @Transactional
    public PaymentResponseDto collectCodPayment(String userEmail, UUID orderId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        boolean isPlatformAdmin = user.getRole() == Role.ADMIN || user.getRole() == Role.SUPER_ADMIN;
        boolean isDeliveryPartner = user.getRole() == Role.DELIVERY_PARTNER;
        boolean isRestaurantStaff = (user.getRole() == Role.RESTAURANT_OWNER || user.getRole() == Role.RESTAURANT_ADMIN)
                && order.getRestaurant().getOwner() != null
                && order.getRestaurant().getOwner().getId().equals(user.getId());

        if (!isPlatformAdmin && !isDeliveryPartner && !isRestaurantStaff) {
            throw new BadRequestException("You are not authorized to collect payment for this restaurant's order.");
        }

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found for order " + orderId));

        if (payment.getMethod() != PaymentMethod.CASH_ON_DELIVERY) {
            throw new BadRequestException("Cannot collect cash payment for a non-COD order (Method: " + payment.getMethod() + ").");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return paymentMapper.toResponseDto(payment);
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(Instant.now());
        Payment saved = paymentRepository.save(payment);

        log.info("COD payment of ₹{} collected for order {} by {}", saved.getAmount(), orderId, userEmail);

        try {
            notificationService.createNotification(
                    order.getUser(),
                    NotificationType.PAYMENT_SUCCESS,
                    "Cash Payment Collected",
                    "Cash payment of ₹" + saved.getAmount() + " for order #" + order.getId().toString().substring(0, 8) + " has been received.",
                    order
            );
        } catch (Exception ex) {
            log.warn("Failed to send COD collection notification: {}", ex.getMessage());
        }

        try {
            if (messagingTemplate != null && orderMapper != null) {
                messagingTemplate.convertAndSend("/topic/orders/" + order.getId() + "/status", orderMapper.toResponseDto(order));
            }
        } catch (Exception ex) {
            log.warn("Failed to broadcast WebSocket status for order {}: {}", order.getId(), ex.getMessage());
        }

        return paymentMapper.toResponseDto(saved);
    }
}
