package com.craveflow.service;

import com.craveflow.dto.PaymentRequestDto;
import com.craveflow.dto.PaymentResponseDto;
import com.craveflow.dto.PaymentStatusUpdateRequest;
import com.craveflow.entity.Order;
import com.craveflow.entity.Payment;
import com.craveflow.entity.User;
import com.craveflow.enums.NotificationType;
import com.craveflow.enums.OrderStatus;
import com.craveflow.enums.PaymentStatus;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.PaymentMapper;
import com.craveflow.repository.OrderRepository;
import com.craveflow.repository.PaymentRepository;
import com.craveflow.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
