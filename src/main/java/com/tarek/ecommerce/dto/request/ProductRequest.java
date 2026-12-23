package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** POST /api/products - mirrors the Node createProductSchema (Joi). */
public record ProductRequest(
        @NotBlank(message = "is required") String title,
        @NotBlank(message = "is required") @Size(min = 20, message = "must be at least 20 characters") String description,
        @NotNull(message = "is required") @PositiveOrZero(message = "must be zero or more") Integer quantity,
        @PositiveOrZero(message = "must be zero or more") Integer sold,
        @NotNull(message = "is required") @DecimalMin(value = "0.0", message = "must be zero or more") BigDecimal price,
        BigDecimal priceAfterDiscount,
        List<String> colors,
        @NotBlank(message = "is required") String imageCover,
        List<String> images,
        @NotNull(message = "is required") Long categoryId,
        List<Long> subcategoryIds,
        Long brandId) {
}
