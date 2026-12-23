package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** POST /api/addToCarts - the Node route reads products[0].product_id; a single product per call. */
public record AddToCartRequest(
        @NotNull(message = "is required") Long productId,
        @Min(value = 1, message = "must be at least 1") Integer quantity) {
}
