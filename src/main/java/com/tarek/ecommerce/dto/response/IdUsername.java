package com.tarek.ecommerce.dto.response;

/** The Node API populates review.user and cart.user_id with the username only. */
public record IdUsername(Long id, String username) {
}
