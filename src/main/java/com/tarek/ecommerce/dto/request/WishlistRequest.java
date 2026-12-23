package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotNull;

public record WishlistRequest(@NotNull(message = "is required") Long productId) {
}
