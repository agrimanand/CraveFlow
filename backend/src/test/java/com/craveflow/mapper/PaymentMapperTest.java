package com.craveflow.mapper;

import com.craveflow.dto.PaymentResponseDto;
import com.craveflow.entity.Order;
import com.craveflow.entity.Payment;
import com.craveflow.enums.PaymentMethod;
import com.craveflow.enums.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMapperTest {

    private PaymentMapper paymentMapper;

    @BeforeEach
    void setUp() {
        paymentMapper = new PaymentMapper();
    }

    @Test
    void toResponseDto_mapsAllFieldsCorrectly() {
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);

        Instant now = Instant.now();
        Payment payment = Payment.builder()
                .order(order)
                .method(PaymentMethod.UPI)
                .status(PaymentStatus.SUCCESS)
                .transactionReference("TXN-12345")
                .amount(new BigDecimal("499.00"))
                .paidAt(now)
                .build();
        payment.setId(paymentId);
        payment.setCreatedAt(now.minusSeconds(60));
        payment.setUpdatedAt(now);

        PaymentResponseDto dto = paymentMapper.toResponseDto(payment);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(paymentId);
        assertThat(dto.orderId()).isEqualTo(orderId);
        assertThat(dto.method()).isEqualTo(PaymentMethod.UPI);
        assertThat(dto.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(dto.transactionReference()).isEqualTo("TXN-12345");
        assertThat(dto.amount()).isEqualByComparingTo("499.00");
        assertThat(dto.paidAt()).isEqualTo(now);
    }

    @Test
    void toResponseDto_handlesNullPayment() {
        assertThat(paymentMapper.toResponseDto(null)).isNull();
    }

    @Test
    void toResponseDto_handlesNullOrder() {
        Payment payment = Payment.builder()
                .order(null)
                .method(PaymentMethod.CASH_ON_DELIVERY)
                .status(PaymentStatus.PENDING)
                .amount(new BigDecimal("150.00"))
                .build();

        PaymentResponseDto dto = paymentMapper.toResponseDto(payment);
        assertThat(dto).isNotNull();
        assertThat(dto.orderId()).isNull();
        assertThat(dto.method()).isEqualTo(PaymentMethod.CASH_ON_DELIVERY);
        assertThat(dto.status()).isEqualTo(PaymentStatus.PENDING);
    }
}
