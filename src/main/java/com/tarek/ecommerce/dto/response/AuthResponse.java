package com.tarek.ecommerce.dto.response;

/** data: { user, token } - the signup and login payload. */
public record AuthResponse(UserResponse user, String token) {
}
