package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.SubCategory;

import java.time.Instant;

public record SubCategoryResponse(Long id, String name, String slug, IdName category,
                                  Instant createdAt, Instant updatedAt) {

    public static SubCategoryResponse from(SubCategory subCategory) {
        if (subCategory == null) {
            return null;
        }
        IdName category = subCategory.getCategory() == null
                ? null
                : new IdName(subCategory.getCategory().getId(), subCategory.getCategory().getName());
        return new SubCategoryResponse(subCategory.getId(), subCategory.getName(), subCategory.getSlug(),
                category, subCategory.getCreatedAt(), subCategory.getUpdatedAt());
    }
}
