package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ApplyCouponRequest(@NotBlank(message = "is required") String coupon) {
}
