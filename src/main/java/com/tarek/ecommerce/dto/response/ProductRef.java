package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Product;

import java.math.BigDecimal;

/** What the Node cart populates for products.product_id: name image imageCover price. */
public record ProductRef(Long id, String name, String image, String imageCover, BigDecimal price) {

    public static ProductRef from(Product product) {
        if (product == null) {
            return null;
        }
        return new ProductRef(product.getId(), product.getTitle(), product.getImageCover(),
                product.getImageCover(), product.getPrice());
    }
}
