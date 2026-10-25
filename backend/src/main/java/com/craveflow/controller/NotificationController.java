package com.craveflow.controller;

import com.craveflow.dto.NotificationResponseDto;
import com.craveflow.dto.PagedResponse;
import com.craveflow.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/notifications")
@Tag(name = "Notifications", description = "Customer notification endpoints")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Operation(summary = "Get notifications", description = "Returns paginated notifications for the authenticated user, sorted newest first")
    @ApiResponse(responseCode = "200", description = "Paginated notifications")
    @GetMapping
    public ResponseEntity<PagedResponse<NotificationResponseDto>> getNotifications(
            Authentication authentication,
            @Parameter(description = "Zero-based page index (>= 0)")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of items per page (1–100)")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        PagedResponse<NotificationResponseDto> response = notificationService.getNotifications(
                authentication.getName(), page, size
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Mark notification as read", description = "Marks a specific notification as read for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Notification marked as read")
    @ApiResponse(responseCode = "400", description = "Unauthorized access or invalid notification ID")
    @ApiResponse(responseCode = "404", description = "Notification not found")
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponseDto> markAsRead(
            Authentication authentication,
            @Parameter(description = "Notification UUID") @PathVariable UUID notificationId
    ) {
        NotificationResponseDto response = notificationService.markAsRead(
                authentication.getName(), notificationId
        );
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Mark all notifications as read", description = "Marks all unread notifications as read for the authenticated user")
    @ApiResponse(responseCode = "200", description = "All notifications marked as read")
    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(Authentication authentication) {
        int count = notificationService.markAllAsRead(authentication.getName());
        return ResponseEntity.ok(Map.of("markedAsRead", count));
    }

    @Operation(summary = "Get unread notification count", description = "Returns the number of unread notifications for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Unread notification count")
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        long count = notificationService.getUnreadCount(authentication.getName());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }
}
