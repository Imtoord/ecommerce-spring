package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.response.ProductResponse;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.ProductRepository;
import com.tarek.ecommerce.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public WishlistService(UserRepository userRepository, ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public void add(Long userId, Long productId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found"));
        boolean already = user.getWishList().stream().anyMatch(item -> item.getId().equals(productId));
        if (already) {
            throw ApiException.badRequest("Product is already in wishlist");
        }
        user.getWishList().add(product);
        userRepository.save(user);
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.getWishList().removeIf(product -> product.getId().equals(productId));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return user.getWishList().stream().map(ProductResponse::from).toList();
    }
}
