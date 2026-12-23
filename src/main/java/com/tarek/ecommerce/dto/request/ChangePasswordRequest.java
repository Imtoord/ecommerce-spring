package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PUT /api/users/changePassword - mirrors the Node changePassword Joi schema. */
public record ChangePasswordRequest(
        @NotBlank(message = "is required") @Size(min = 8, message = "must be at least 8 characters") String currentPassword,
        @NotBlank(message = "is required") @Size(min = 8, message = "must be at least 8 characters") String newPassword,
        @NotBlank(message = "is required") @Size(min = 8, message = "must be at least 8 characters") String confirmPassword) {
}
