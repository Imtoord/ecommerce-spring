package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Review;

import java.time.Instant;

public record ReviewResponse(Long id, String title, Integer rating, IdUsername user, Long product,
                             Instant createdAt, Instant updatedAt) {

    public static ReviewResponse from(Review review) {
        if (review == null) {
            return null;
        }
        IdUsername user = review.getUser() == null ? null
                : new IdUsername(review.getUser().getId(), review.getUser().getUsername());
        return new ReviewResponse(review.getId(), review.getTitle(), review.getRating(), user,
                review.getProduct() == null ? null : review.getProduct().getId(),
                review.getCreatedAt(), review.getUpdatedAt());
    }
}
