package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Category;

import java.time.Instant;

public record CategoryResponse(Long id, String name, String slug, String image, Instant createdAt, Instant updatedAt) {

    public static CategoryResponse from(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(category.getId(), category.getName(), category.getSlug(),
                category.getImage(), category.getCreatedAt(), category.getUpdatedAt());
    }
}
