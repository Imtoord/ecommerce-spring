package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Brand;

import java.time.Instant;

public record BrandResponse(Long id, String name, String slug, String image, Instant createdAt, Instant updatedAt) {

    public static BrandResponse from(Brand brand) {
        if (brand == null) {
            return null;
        }
        return new BrandResponse(brand.getId(), brand.getName(), brand.getSlug(), brand.getImage(),
                brand.getCreatedAt(), brand.getUpdatedAt());
    }
}
