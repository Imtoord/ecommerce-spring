package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponRequest(
        @NotBlank(message = "is required") String name,
        @NotNull(message = "is required") Instant expired,
        @NotNull(message = "is required") @DecimalMin(value = "0.0", message = "must be zero or more") @DecimalMax(value = "100.0", message = "must be at most 100") BigDecimal discount) {
}
