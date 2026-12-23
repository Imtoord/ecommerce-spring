package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubCategoryRequest(
        @NotBlank(message = "is required") @Size(min = 3, message = "must be at least 3 characters") String name,
        @NotNull(message = "is required") Long categoryId) {
}
