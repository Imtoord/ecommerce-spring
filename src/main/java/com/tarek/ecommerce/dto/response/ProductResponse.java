package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.SubCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponse(
        Long id,
        String title,
        String slug,
        String description,
        Integer quantity,
        Integer sold,
        BigDecimal price,
        BigDecimal priceAfterDiscount,
        List<String> colors,
        String imageCover,
        List<String> images,
        IdName category,
        List<IdName> subcategories,
        IdName brand,
        BigDecimal averageRating,
        Integer reviewCount,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<ReviewResponse> reviews,
        Instant createdAt,
        Instant updatedAt) {

    public static ProductResponse from(Product product) {
        return from(product, null);
    }

    public static ProductResponse from(Product product, List<ReviewResponse> reviews) {
        if (product == null) {
            return null;
        }
        IdName category = product.getCategory() == null ? null
                : new IdName(product.getCategory().getId(), product.getCategory().getName());
        List<IdName> subcategories = product.getSubcategories() == null ? List.of()
                : product.getSubcategories().stream()
                .map((SubCategory sub) -> new IdName(sub.getId(), sub.getName()))
                .toList();
        IdName brand = product.getBrand() == null ? null
                : new IdName(product.getBrand().getId(), product.getBrand().getName());
        return new ProductResponse(
                product.getId(),
                product.getTitle(),
                product.getSlug(),
                product.getDescription(),
                product.getQuantity(),
                product.getSold(),
                product.getPrice(),
                product.getPriceAfterDiscount(),
                product.getColors() == null ? List.of() : List.copyOf(product.getColors()),
                product.getImageCover(),
                product.getImages() == null ? List.of() : List.copyOf(product.getImages()),
                category,
                subcategories,
                brand,
                product.getAverageRating(),
                product.getReviewCount(),
                reviews,
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
