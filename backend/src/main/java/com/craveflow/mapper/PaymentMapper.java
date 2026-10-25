package com.craveflow.mapper;

import com.craveflow.dto.PaymentResponseDto;
import com.craveflow.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponseDto toResponseDto(Payment payment) {
        if (payment == null) {
            return null;
        }

        return new PaymentResponseDto(
                payment.getId(),
                payment.getOrder() != null ? payment.getOrder().getId() : null,
                payment.getMethod(),
                payment.getStatus(),
                payment.getTransactionReference(),
                payment.getAmount(),
                payment.getPaidAt(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
