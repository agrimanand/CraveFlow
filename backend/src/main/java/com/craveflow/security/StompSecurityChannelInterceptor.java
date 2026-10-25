package com.craveflow.security;

import com.craveflow.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class StompSecurityChannelInterceptor implements ChannelInterceptor {

    private static final Pattern ORDER_TOPIC_PATTERN = Pattern.compile("^/topic/orders/([a-fA-F0-9\\-]+)/(status|tracking)$");

    private final JwtService jwtService;
    private final OrderService orderService;

    public StompSecurityChannelInterceptor(JwtService jwtService, @Lazy OrderService orderService) {
        this.jwtService = jwtService;
        this.orderService = orderService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        } else {
            token = accessor.getFirstNativeHeader("token");
        }

        if (token != null && jwtService.isTokenValid(token)) {
            String email = jwtService.getEmailFromToken(token);
            String role = jwtService.getRoleFromToken(token);
            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
            var auth = new UsernamePasswordAuthenticationToken(email, null, authorities);
            accessor.setUser(auth);
            log.debug("STOMP connection authenticated for user: {}", email);
        }
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }

        Matcher matcher = ORDER_TOPIC_PATTERN.matcher(destination);
        if (matcher.matches()) {
            if (accessor.getUser() == null) {
                log.warn("Rejected unauthenticated WebSocket subscription to {}", destination);
                throw new AccessDeniedException("Authentication required to subscribe to order topics");
            }

            String orderIdStr = matcher.group(1);
            String userEmail = accessor.getUser().getName();

            try {
                UUID orderId = UUID.fromString(orderIdStr);
                if (!orderService.hasOrderAccess(userEmail, orderId)) {
                    log.warn("User {} unauthorized to subscribe to order topic {}", userEmail, destination);
                    throw new AccessDeniedException("Unauthorized subscription to order " + orderId);
                }
                log.debug("Authorized WebSocket subscription to {} for user {}", destination, userEmail);
            } catch (IllegalArgumentException e) {
                throw new AccessDeniedException("Invalid order UUID in topic destination");
            }
        }
    }
}
