package com.tarek.ecommerce.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AddressRequest(
        @NotBlank(message = "is required") String city,
        @NotBlank(message = "is required") String phone,
        @NotBlank(message = "is required") String alias,
        @NotBlank(message = "is required") String details) {
}
