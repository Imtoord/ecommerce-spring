package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCartItemRequest(
        @NotNull(message = "is required") @Min(value = 1, message = "must be at least 1") Integer quantity) {
}
