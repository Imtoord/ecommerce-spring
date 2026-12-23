package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/auth/login - username OR email plus password. */
public record LoginRequest(
        String username,
        String email,
        @NotBlank(message = "is required") @Size(min = 8, message = "must be at least 8 characters") String password) {
}
