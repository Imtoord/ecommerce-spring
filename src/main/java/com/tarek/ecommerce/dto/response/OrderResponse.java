package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tarek.ecommerce.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Keeps the Node order field names: cartItems, taxPrice, total_price, isPaid, isDelivered. */
public record OrderResponse(
        Long id,
        IdUsername user,
        List<OrderItemResponse> cartItems,
        BigDecimal taxPrice,
        BigDecimal shippingPrice,
        @JsonProperty("total_price") BigDecimal totalPrice,
        String paymentMethod,
        @JsonProperty("isPaid") boolean isPaid,
        Instant paidAt,
        @JsonProperty("isDelivered") boolean isDelivered,
        Instant deliveredAt,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(Order order) {
        IdUsername user = order.getUser() == null ? null
                : new IdUsername(order.getUser().getId(), order.getUser().getUsername());
        return new OrderResponse(
                order.getId(),
                user,
                order.getCartItems().stream().map(OrderItemResponse::from).toList(),
                order.getTaxPrice(),
                order.getShippingPrice(),
                order.getTotalPrice(),
                order.getPaymentMethod().name(),
                order.isPaid(),
                order.getPaidAt(),
                order.isDelivered(),
                order.getDeliveredAt(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
