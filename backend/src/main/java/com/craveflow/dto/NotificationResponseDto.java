package com.craveflow.dto;

import com.craveflow.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponseDto(
        UUID id,
        UUID userId,
        UUID orderId,
        NotificationType type,
        String title,
        String message,
        boolean isRead,
        Instant readAt,
        Instant createdAt
) {
}
