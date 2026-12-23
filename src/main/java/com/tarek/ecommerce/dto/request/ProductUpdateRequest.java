package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** PUT /api/products/{id} - every field optional, like the Node UpdateProductSchema. */
public record ProductUpdateRequest(
        String title,
        @Size(min = 20, message = "must be at least 20 characters") String description,
        @PositiveOrZero(message = "must be zero or more") Integer quantity,
        @PositiveOrZero(message = "must be zero or more") Integer sold,
        @DecimalMin(value = "0.0", message = "must be zero or more") BigDecimal price,
        BigDecimal priceAfterDiscount,
        List<String> colors,
        String imageCover,
        List<String> images,
        Long categoryId,
        List<Long> subcategoryIds,
        Long brandId) {
}
