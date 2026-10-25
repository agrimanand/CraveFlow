package com.craveflow.mapper;

import com.craveflow.dto.NotificationResponseDto;
import com.craveflow.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponseDto toResponseDto(Notification notification) {
        return new NotificationResponseDto(
                notification.getId(),
                notification.getUser() != null ? notification.getUser().getId() : null,
                notification.getOrder() != null ? notification.getOrder().getId() : null,
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
