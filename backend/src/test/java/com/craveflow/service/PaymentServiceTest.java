package com.craveflow.service;

import com.craveflow.dto.*;
import com.craveflow.entity.*;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.PaymentMethod;
import com.craveflow.enums.PaymentStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.PaymentMapper;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.PaymentRepository;
import com.craveflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @Spy
    private PaymentMapper paymentMapper = new PaymentMapper();

    @InjectMocks
    private PaymentService paymentService;

    private User customer;
    private User otherCustomer;
    private User restaurantOwner;
    private User admin;
    private Restaurant restaurant;
    private Order order;

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .name("Alice")
                .email("alice@test.com")
                .role(Role.CUSTOMER)
                .build();
        customer.setId(UUID.randomUUID());

        otherCustomer = User.builder()
                .name("Bob")
                .email("bob@test.com")
                .role(Role.CUSTOMER)
                .build();
        otherCustomer.setId(UUID.randomUUID());

        restaurantOwner = User.builder()
                .name("Chef Marco")
                .email("owner@test.com")
                .role(Role.RESTAURANT_OWNER)
                .build();
        restaurantOwner.setId(UUID.randomUUID());

        admin = User.builder()
                .name("Admin User")
                .email("admin@test.com")
                .role(Role.ADMIN)
                .build();
        admin.setId(UUID.randomUUID());

        restaurant = Restaurant.builder()
                .name("Pasta Palace")
                .owner(restaurantOwner)
                .isActive(true)
                .isOpen(true)
                .build();
        restaurant.setId(UUID.randomUUID());

        order = Order.builder()
                .user(customer)
                .restaurant(restaurant)
                .status(OrderStatus.PLACED)
                .totalAmount(new BigDecimal("350.00"))
                .placedAt(Instant.now())
                .build();
        order.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Create Payment - Successful with UPI")
    void createPayment_success_upi() {
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.UPI, new BigDecimal("350.00"), "UPI-12345");

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        PaymentResponseDto response = paymentService.createPayment("alice@test.com", request);

        assertThat(response).isNotNull();
        assertThat(response.orderId()).isEqualTo(order.getId());
        assertThat(response.method()).isEqualTo(PaymentMethod.UPI);
        assertThat(response.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.amount()).isEqualByComparingTo("350.00");
        assertThat(response.transactionReference()).isEqualTo("UPI-12345");
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    @DisplayName("Create Payment - Successful with CASH_ON_DELIVERY generates transaction reference")
    void createPayment_success_cashOnDelivery() {
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.CASH_ON_DELIVERY, new BigDecimal("350.00"), null);

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        PaymentResponseDto response = paymentService.createPayment("alice@test.com", request);

        assertThat(response).isNotNull();
        assertThat(response.method()).isEqualTo(PaymentMethod.CASH_ON_DELIVERY);
        assertThat(response.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.transactionReference()).startsWith("TXN-");
    }

    @Test
    @DisplayName("Create Payment - Non-existent order throws ResourceNotFoundException")
    void createPayment_nonExistentOrder_throwsException() {
        UUID randomOrderId = UUID.randomUUID();
        PaymentRequestDto request = new PaymentRequestDto(randomOrderId, PaymentMethod.CARD, new BigDecimal("100.00"));

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(randomOrderId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.createPayment("alice@test.com", request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Order");
    }

    @Test
    @DisplayName("Create Payment - Another customer's order throws BadRequestException")
    void createPayment_differentCustomer_throwsException() {
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.CARD, new BigDecimal("350.00"));

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(otherCustomer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> paymentService.createPayment("bob@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to the authenticated user");
    }

    @Test
    @DisplayName("Create Payment - Duplicate payment for same order throws BadRequestException")
    void createPayment_duplicatePayment_throwsException() {
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.CARD, new BigDecimal("350.00"));
        Payment existingPayment = Payment.builder().order(order).status(PaymentStatus.PENDING).build();

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.of(existingPayment));

        assertThatThrownBy(() -> paymentService.createPayment("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("A payment already exists for this order");
    }

    @Test
    @DisplayName("Create Payment - Incorrect payment amount throws BadRequestException")
    void createPayment_incorrectAmount_throwsException() {
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.CARD, new BigDecimal("200.00"));

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.createPayment("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Payment amount does not match the order total amount");
    }

    @Test
    @DisplayName("Create Payment - Cancelled order throws BadRequestException")
    void createPayment_cancelledOrder_throwsException() {
        order.setStatus(OrderStatus.CANCELLED);
        PaymentRequestDto request = new PaymentRequestDto(order.getId(), PaymentMethod.CARD, new BigDecimal("350.00"));

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> paymentService.createPayment("alice@test.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot pay for a cancelled order");
    }

    @Test
    @DisplayName("Update Status - PENDING to SUCCESS sets paidAt")
    void updatePaymentStatus_pendingToSuccess_setsPaidAt() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.CARD)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.SUCCESS);
        PaymentResponseDto result = paymentService.updatePaymentStatus("owner@test.com", paymentId, req);

        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.paidAt()).isNotNull();
        verify(paymentRepository).save(payment);
    }

    @Test
    @DisplayName("Update Status - PENDING to FAILED")
    void updatePaymentStatus_pendingToFailed_success() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.FAILED);
        PaymentResponseDto result = paymentService.updatePaymentStatus("owner@test.com", paymentId, req);

        assertThat(result.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(result.paidAt()).isNull();
    }

    @Test
    @DisplayName("Update Status - Invalid Transition throws BadRequestException")
    void updatePaymentStatus_invalidTransition_throwsException() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.FAILED)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.SUCCESS);

        assertThatThrownBy(() -> paymentService.updatePaymentStatus("owner@test.com", paymentId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot transition payment status from FAILED to SUCCESS");
    }

    @Test
    @DisplayName("Update Status - Same status throws BadRequestException")
    void updatePaymentStatus_sameStatus_throwsException() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.PENDING);

        assertThatThrownBy(() -> paymentService.updatePaymentStatus("owner@test.com", paymentId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already in PENDING status");
    }

    @Test
    @DisplayName("Update Status - Customer cannot update status")
    void updatePaymentStatus_customerUnauthorized_throwsException() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        PaymentStatusUpdateRequest req = new PaymentStatusUpdateRequest(PaymentStatus.SUCCESS);

        assertThatThrownBy(() -> paymentService.updatePaymentStatus("alice@test.com", paymentId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission to update payment status");
    }

    @Test
    @DisplayName("Refund Payment - Successful transition from SUCCESS to REFUNDED")
    void refundPayment_success() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.CARD)
                .status(PaymentStatus.SUCCESS)
                .amount(new BigDecimal("350.00"))
                .paidAt(Instant.now())
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponseDto result = paymentService.refundPayment("owner@test.com", paymentId);

        assertThat(result.status()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    @DisplayName("Refund Payment - Fails if payment is not SUCCESS")
    void refundPayment_nonSuccessfulPayment_throwsException() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.CARD)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(restaurantOwner));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.refundPayment("owner@test.com", paymentId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only successful payments can be refunded");
    }

    @Test
    @DisplayName("Get Payment By ID - Customer viewing their own payment succeeds")
    void getPaymentById_customerOwner_success() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.SUCCESS)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        PaymentResponseDto result = paymentService.getPaymentById("alice@test.com", paymentId);
        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(paymentId);
    }

    @Test
    @DisplayName("Get Payment By ID - Other customer denied access")
    void getPaymentById_otherCustomer_throwsException() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.SUCCESS)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(otherCustomer));
        when(paymentRepository.findByIdWithOrder(paymentId)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.getPaymentById("bob@test.com", paymentId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission to view this payment");
    }

    @Test
    @DisplayName("Get Payment By Order ID - Success")
    void getPaymentByOrderId_success() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.SUCCESS)
                .amount(new BigDecimal("350.00"))
                .build();
        payment.setId(paymentId);

        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(paymentRepository.findByOrderIdWithOrder(order.getId())).thenReturn(Optional.of(payment));

        PaymentResponseDto result = paymentService.getPaymentByOrderId("alice@test.com", order.getId());
        assertThat(result).isNotNull();
        assertThat(result.orderId()).isEqualTo(order.getId());
    }

    @Test
    @DisplayName("Create Razorpay Order - Missing keys throws BadRequestException")
    void createRazorpayOrder_missingKeys_throwsBadRequestException() {
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        paymentService.setRazorpayKeys("", "");

        assertThatThrownBy(() -> paymentService.createRazorpayOrder("alice@test.com", order.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Razorpay test keys are not configured");
    }

    @Test
    @DisplayName("Verify Razorpay Payment - Invalid signature throws BadRequestException and marks FAILED")
    void verifyRazorpayPayment_invalidSignature_throwsBadRequestException() {
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        Payment pendingPayment = Payment.builder()
                .order(order)
                .status(PaymentStatus.PENDING)
                .amount(order.getTotalAmount())
                .method(PaymentMethod.UPI)
                .build();
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.of(pendingPayment));

        paymentService.setRazorpayKeys("rzp_test_123", "secret_key_xyz");

        RazorpayVerifyRequest verifyRequest = new RazorpayVerifyRequest(
                order.getId(),
                "order_12345",
                "pay_67890",
                "fake_signature_abc"
        );

        assertThatThrownBy(() -> paymentService.verifyRazorpayPayment("alice@test.com", verifyRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Payment verification failed: Invalid cryptographic signature");

        assertThat(pendingPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        verify(paymentRepository).save(pendingPayment);
    }

    @Test
    @DisplayName("Verify Razorpay Payment - Valid signature authorizes payment and confirms order")
    void verifyRazorpayPayment_validSignature_success() throws Exception {
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        Payment pendingPayment = Payment.builder()
                .order(order)
                .status(PaymentStatus.PENDING)
                .amount(order.getTotalAmount())
                .method(PaymentMethod.UPI)
                .build();
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.of(pendingPayment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String testSecret = "my_super_secret_test_key";
        paymentService.setRazorpayKeys("rzp_test_123", testSecret);

        String razorpayOrderId = "order_test_98765";
        String razorpayPaymentId = "pay_test_54321";

        // Generate authentic HMAC-SHA256 signature
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        javax.crypto.spec.SecretKeySpec secretKey = new javax.crypto.spec.SecretKeySpec(testSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKey);
        byte[] hash = mac.doFinal((razorpayOrderId + "|" + razorpayPaymentId).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String validSignature = java.util.HexFormat.of().formatHex(hash);

        RazorpayVerifyRequest verifyRequest = new RazorpayVerifyRequest(
                order.getId(),
                razorpayOrderId,
                razorpayPaymentId,
                validSignature
        );

        PaymentResponseDto response = paymentService.verifyRazorpayPayment("alice@test.com", verifyRequest);

        assertThat(response).isNotNull();
        assertThat(pendingPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(pendingPayment.getTransactionReference()).isEqualTo(razorpayPaymentId);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Process Cash on Delivery - Sets PENDING status and confirms order")
    void processCashOnDelivery_success() {
        when(userRepository.findByEmail("alice@test.com")).thenReturn(Optional.of(customer));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponseDto response = paymentService.processCashOnDelivery("alice@test.com", order.getId());

        assertThat(response).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(orderRepository).save(order);
        verify(paymentRepository).save(any(Payment.class));
    }
}
