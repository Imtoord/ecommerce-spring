package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tarek.ecommerce.entity.CartItem;

public record CartItemResponse(
        Long id,
        @JsonProperty("product_id") ProductRef productId,
        Integer quantity) {

    public static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getId(), ProductRef.from(item.getProduct()), item.getQuantity());
    }
}
