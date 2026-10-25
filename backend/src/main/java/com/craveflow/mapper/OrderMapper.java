package com.craveflow.mapper;

import com.craveflow.dto.OrderItemResponseDto;
import com.craveflow.dto.OrderResponseDto;
import com.craveflow.dto.OrderSummaryResponseDto;
import com.craveflow.entity.Address;
import com.craveflow.entity.Order;
import com.craveflow.entity.OrderItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public OrderResponseDto toResponseDto(Order order) {
        if (order == null) {
            return null;
        }

        List<OrderItemResponseDto> items = order.getItems() != null
                ? order.getItems().stream().map(this::toItemResponseDto).toList()
                : List.of();

        return new OrderResponseDto(
                order.getId(),
                order.getUser() != null ? order.getUser().getId() : null,
                order.getUser() != null ? order.getUser().getName() : null,
                order.getUser() != null ? order.getUser().getEmail() : null,
                order.getUser() != null ? order.getUser().getPhone() : null,
                order.getRestaurant() != null ? order.getRestaurant().getId() : null,
                order.getRestaurant() != null ? order.getRestaurant().getName() : null,
                order.getDeliveryAddress() != null ? order.getDeliveryAddress().getId() : null,
                formatAddress(order.getDeliveryAddress()),
                order.getStatus(),
                order.getSubtotal(),
                order.getDeliveryFee(),
                order.getTax(),
                order.getDiscount(),
                order.getTotalAmount(),
                order.getSpecialInstructions(),
                order.getPlacedAt(),
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public OrderItemResponseDto toItemResponseDto(OrderItem item) {
        if (item == null) {
            return null;
        }

        return new OrderItemResponseDto(
                item.getId(),
                item.getFoodItem() != null ? item.getFoodItem().getId() : null,
                item.getFoodName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getTotalPrice(),
                item.getCustomizations()
        );
    }

    public OrderSummaryResponseDto toSummaryDto(Order order) {
        if (order == null) {
            return null;
        }

        int totalItems = order.getItems() != null
                ? order.getItems().stream().mapToInt(OrderItem::getQuantity).sum()
                : 0;

        return new OrderSummaryResponseDto(
                order.getId(),
                order.getUser() != null ? order.getUser().getId() : null,
                order.getUser() != null ? order.getUser().getName() : null,
                order.getRestaurant() != null ? order.getRestaurant().getId() : null,
                order.getRestaurant() != null ? order.getRestaurant().getName() : null,
                order.getStatus(),
                totalItems,
                order.getTotalAmount(),
                order.getPlacedAt()
        );
    }

    public String formatAddress(Address address) {
        if (address == null) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append(address.getAddressLine1());

        if (address.getAddressLine2() != null && !address.getAddressLine2().isBlank()) {
            sb.append(", ").append(address.getAddressLine2().trim());
        }

        sb.append(", ").append(address.getCity())
                .append(", ").append(address.getState());

        if (address.getPostalCode() != null && !address.getPostalCode().isBlank()) {
            sb.append(" - ").append(address.getPostalCode().trim());
        }

        return sb.toString();
    }
}
