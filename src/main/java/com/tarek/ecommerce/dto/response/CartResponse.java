package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tarek.ecommerce.entity.Cart;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Keeps the Node cart field names: user_id, total_price, total_price_after_discount. */
public record CartResponse(
        Long id,
        @JsonProperty("user_id") IdUsername userId,
        List<CartItemResponse> products,
        @JsonProperty("total_price") BigDecimal totalPrice,
        @JsonProperty("coupon_name") @JsonInclude(JsonInclude.Include.NON_NULL) String couponName,
        @JsonProperty("total_price_after_discount") @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal totalPriceAfterDiscount,
        Instant createdAt,
        Instant updatedAt) {

    public static CartResponse from(Cart cart) {
        if (cart == null) {
            return null;
        }
        IdUsername user = cart.getUser() == null ? null
                : new IdUsername(cart.getUser().getId(), cart.getUser().getUsername());
        return new CartResponse(
                cart.getId(),
                user,
                cart.getItems().stream().map(CartItemResponse::from).toList(),
                cart.getTotalPrice(),
                cart.getCouponName(),
                cart.getTotalPriceAfterDiscount(),
                cart.getCreatedAt(),
                cart.getUpdatedAt());
    }
}
