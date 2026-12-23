package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.WishlistRequest;
import com.tarek.ecommerce.dto.response.ProductResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.WishlistService;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wishList")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@AuthenticationPrincipal AuthUser principal,
                                                   @Valid @RequestBody WishlistRequest request) {
        wishlistService.add(principal.id(), request.productId());
        return ResponseEntity.ok(Responses.message("Product added to wishlist"));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Map<String, Object>> remove(@AuthenticationPrincipal AuthUser principal,
                                                      @PathVariable Long productId) {
        wishlistService.remove(principal.id(), productId);
        return ResponseEntity.ok(Responses.message("Product removed from wishlist"));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal AuthUser principal) {
        List<ProductResponse> products = wishlistService.list(principal.id());
        return ResponseEntity.ok(Map.of("success", true, "wishList", products));
    }
}
