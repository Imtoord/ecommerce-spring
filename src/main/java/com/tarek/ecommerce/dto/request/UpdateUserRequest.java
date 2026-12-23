package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.Email;

/** PUT /api/users/updateUser and PUT /api/users/{id} - every field optional. */
public record UpdateUserRequest(
        String username,
        @Email(message = "must be a valid email") String email,
        String firstName,
        String lastName,
        String profileImage) {
}
