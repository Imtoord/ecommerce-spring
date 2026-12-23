package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(
        String title,
        @NotNull(message = "is required") @Min(value = 1, message = "must be at least 1") @Max(value = 5, message = "must be at most 5") Integer rating) {
}
