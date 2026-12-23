package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tarek.ecommerce.entity.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        @JsonProperty("product_id") ProductRef productId,
        Integer quantity,
        String color,
        BigDecimal price) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), ProductRef.from(item.getProduct()), item.getQuantity(),
                item.getColor(), item.getPrice());
    }
}
