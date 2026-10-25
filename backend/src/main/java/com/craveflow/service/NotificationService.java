package com.craveflow.service;

import com.craveflow.dto.NotificationResponseDto;
import com.craveflow.dto.PagedResponse;
import com.craveflow.entity.Notification;
import com.craveflow.entity.Order;
import com.craveflow.entity.User;
import com.craveflow.enums.NotificationType;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.NotificationMapper;
import com.craveflow.repository.NotificationRepository;
import com.craveflow.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               NotificationMapper notificationMapper,
                               SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.notificationMapper = notificationMapper;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Creates and persists a notification, then attempts real-time WebSocket delivery.
     * WebSocket delivery failure does NOT affect notification persistence.
     */
    @Transactional
    public NotificationResponseDto createNotification(User recipient,
                                                       NotificationType type,
                                                       String title,
                                                       String message,
                                                       Order order) {
        Notification notification = Notification.builder()
                .user(recipient)
                .order(order)
                .type(type)
                .title(title)
                .message(message)
                .build();

        Notification saved = notificationRepository.save(notification);
        NotificationResponseDto dto = notificationMapper.toResponseDto(saved);

        // Attempt real-time WebSocket delivery — failure is non-fatal
        try {
            messagingTemplate.convertAndSendToUser(
                    recipient.getId().toString(),
                    "/queue/notifications",
                    dto
            );
        } catch (Exception ex) {
            log.warn("Failed to send WebSocket notification to user {}: {}",
                    recipient.getId(), ex.getMessage());
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponseDto> getNotifications(String userEmail, int page, int size) {
        User user = findUserByEmail(userEmail);

        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notificationPage = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);

        List<NotificationResponseDto> content = notificationPage.getContent().stream()
                .map(notificationMapper::toResponseDto)
                .toList();

        return new PagedResponse<>(
                content,
                notificationPage.getNumber(),
                notificationPage.getSize(),
                notificationPage.getTotalElements(),
                notificationPage.getTotalPages(),
                notificationPage.hasNext()
        );
    }

    @Transactional
    public NotificationResponseDto markAsRead(String userEmail, UUID notificationId) {
        User user = findUserByEmail(userEmail);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You do not have permission to update this notification.");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }

        return notificationMapper.toResponseDto(notification);
    }

    @Transactional
    public int markAllAsRead(String userEmail) {
        User user = findUserByEmail(userEmail);
        return notificationRepository.markAllAsRead(user.getId(), Instant.now());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String userEmail) {
        User user = findUserByEmail(userEmail);
        return notificationRepository.countByUserIdAndIsReadFalse(user.getId());
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
